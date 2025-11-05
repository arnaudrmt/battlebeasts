package fr.arnaud.battlebeasts.game.arena.impl;

import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.game.arena.AbstractArena;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.managers.PlayerScoreboardManager;
import fr.arnaud.battlebeasts.managers.util.PlotManager;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.utils.BossBarManager;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import fr.arnaud.battlebeasts.utils.TitleUtils;
import net.minecraft.server.v1_13_R2.BossBattle;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Collectors;

public class PlayerArena extends AbstractArena {

    private static final int PLACEMENT_DURATION = 30;
    private static final int ELO_CHANGE = 25;
    private static final int EXP_PER_SURVIVOR = 100;
    private static final double RARE_WEAPON_DROP_CHANCE = 0.05;
    private static final long POST_BATTLE_TELEPORT_DELAY = 100L;

    private static final double PLAYER_SPAWN_Y_OFFSET = 1.0;
    private static final double PLAYER_1_SPAWN_Z_OFFSET = -15.0;
    private static final double PLAYER_2_SPAWN_Z_OFFSET = 15.0;
    private static final float PLAYER_1_SPAWN_YAW = 0f;
    private static final float PLAYER_2_SPAWN_YAW = 180f;
    private static final double PLACEMENT_RANDOM_X_RANGE = 20.0;
    private static final double PLACEMENT_RANDOM_Z_RANGE = 14.0;

    private final Player player1;
    private final Player player2;
    private final Map<UUID, List<Card>> decks = new HashMap<>();

    public PlayerArena(World world, PlotManager plotManager, Player player1, Player player2) {
        super(world, plotManager);
        this.player1 = Objects.requireNonNull(player1, "Player1 cannot be null");
        this.player2 = Objects.requireNonNull(player2, "Player2 cannot be null");

        for (Player player : getPlayers()) {
            UUID uuid = player.getUniqueId();
            spawnedMobs.put(uuid, new ArrayList<>());
            PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(uuid);
            if (profile != null) {
                decks.put(uuid, profile.getActiveDeck());
            } else {
                decks.put(uuid, new ArrayList<>());
                plugin.getLogger().warning("Could not load deck for player " + player.getName() + " in arena " + arenaId);
            }
        }
    }

    @Override
    public void start() {

        Location p1Spawn = getCenterLocation().add(0, PLAYER_SPAWN_Y_OFFSET, PLAYER_1_SPAWN_Z_OFFSET);
        p1Spawn.setYaw(PLAYER_1_SPAWN_YAW);
        setupPlayer(player1, p1Spawn);

        Location p2Spawn = getCenterLocation().add(0, PLAYER_SPAWN_Y_OFFSET, PLAYER_2_SPAWN_Z_OFFSET);
        p2Spawn.setYaw(PLAYER_2_SPAWN_YAW);
        setupPlayer(player2, p2Spawn);

        startPlacementPhase(PLACEMENT_DURATION);
    }

    @Override
    protected void startBattlePhase() {

        currentState = GameState.BATTLE;

        autoPlaceRemainingCards(player1);
        autoPlaceRemainingCards(player2);

        getPlayers().forEach(player -> {
            player.getInventory().clear();
            TitleUtils.sendTitle(player, ChatColor.RED + "" + ChatColor.BOLD + "FIGHT!", "", 5, 20, 10);
        });

        List<Entity> team1Mobs = spawnedMobs.get(player1.getUniqueId());
        List<Entity> team2Mobs = spawnedMobs.get(player2.getUniqueId());

        if (team1Mobs == null || team2Mobs == null) {
            plugin.getLogger().severe("A team's mob list was null at the start of battle in arena " + arenaId);
            return;
        }

        team1Mobs.forEach(mob -> ((IBattleBeast) ((CraftEntity) mob).getHandle()).setEnemyTargets(team2Mobs));
        team2Mobs.forEach(mob -> ((IBattleBeast) ((CraftEntity) mob).getHandle()).setEnemyTargets(team1Mobs));

        setupScoreboardTeams(team1Mobs, team2Mobs);
        updateTugOfWarBar();
    }

    @Override
    public boolean hasEveryonePlaced() {
        return decks.entrySet().stream().allMatch(entry -> {
            int deckSize = (int) entry.getValue().stream().filter(Objects::nonNull).count();
            int placedCount = spawnedMobs.getOrDefault(entry.getKey(), Collections.emptyList()).size();
            return placedCount >= deckSize;
        });
    }

    private void setupPlayer(Player player, Location spawnPoint) {
        player.teleport(spawnPoint);
        player.getInventory().clear();
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(true);
        player.setFlying(true);

        List<Card> playerDeck = decks.get(player.getUniqueId());
        if (playerDeck != null) {
            for (int i = 0; i < playerDeck.size(); i++) {
                Card card = playerDeck.get(i);
                if (card != null) {
                    player.getInventory().setItem(i, card.getTemplate().getItem());
                }
            }
        }
    }

    @Override
    public void onCardPlace(PlayerInteractEvent event) {
        if (currentState != GameState.PLACEMENT || event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        Block clickedBlock = event.getClickedBlock();
        ItemStack itemInHand = player.getInventory().getItemInHand();
        ItemMeta meta = itemInHand.getItemMeta();

        if (clickedBlock == null || itemInHand.getType() == Material.AIR || meta == null) return;

        event.setCancelled(true);

        Location placementLoc = clickedBlock.getLocation().add(0.5, 1, 0.5);
        boolean isPlayer1 = player.getUniqueId().equals(player1.getUniqueId());

        if ((isPlayer1 && placementLoc.getZ() >= 0) || (!isPlayer1 && placementLoc.getZ() <= 0)) {
            player.sendMessage(ChatColor.RED + "You can only place on your side of the arena!");
            return;
        }

        String handItemName = ChatColor.stripColor(meta.getDisplayName());
        Card cardToPlace = decks.get(player.getUniqueId()).stream()
                .filter(c -> c != null && ChatColor.stripColor(c.getTemplate().getDisplayName()).equals(handItemName))
                .findFirst()
                .orElse(null);

        if (cardToPlace == null) return;

        Entity mob = plugin.getMobManager().spawnBattleCard(cardToPlace, plotOrigin, placementLoc);
        registerSpawnedMob(player.getUniqueId(), mob);

        player.getInventory().removeItem(itemInHand);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
    }

    @Override
    public void onDamageInArena(LivingEntity attacker, LivingEntity victim) {
        UUID attackerOwner = getMobOwner(attacker.getUniqueId());
        UUID victimOwner = getMobOwner(victim.getUniqueId());

        if (attackerOwner == null || victimOwner == null || attackerOwner.equals(victimOwner)) return;

        CombatUtils.applyCustomDamage(attacker, victim);

        if (victim.isDead() || victim.getHealth() <= 0) {
            onMobDeath(victimOwner, victim);
        }

        updateTugOfWarBar();
    }

    @Override
    public void onPlayerQuit(Player player) {
        UUID winnerUUID = player.equals(player1) ? player2.getUniqueId() : player1.getUniqueId();
        endBattle(winnerUUID, player.getUniqueId());
    }

    @Override
    public void endBattle(UUID winnerUUID, UUID loserUUID) {
        if (currentState == GameState.FINISHED) return;
        currentState = GameState.FINISHED;

        final Player winner = Bukkit.getPlayer(winnerUUID);
        final Player loser = Bukkit.getPlayer(loserUUID);

        cleanupScoreboardsAndBossBars();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<Integer, Integer> expGains = new HashMap<>();

            if (winner != null && winner.isOnline()) {
                handleWinnerRewards(winner, expGains);
            }

            if (loser != null && loser.isOnline()) {
                handleLoser(loser);
            }

            new PlayerProfileDAO().updatePostMatchStats(winnerUUID, loserUUID, ELO_CHANGE, expGains);

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                getPlayers().stream().filter(Player::isOnline).forEach(plugin.getLabManager()::onPlayerJoin);
                cleanUp();
            }, POST_BATTLE_TELEPORT_DELAY);
        });
    }

    private void handleWinnerRewards(Player winner, Map<Integer, Integer> expGains) {
        PlayerProfile winnerProfile = plugin.getPlayerProfileManager().getProfile(winner.getUniqueId());
        if (winnerProfile == null) return;

        winnerProfile.setElo(winnerProfile.getElo() + ELO_CHANGE);

        Bukkit.getScheduler().runTask(plugin, () -> {
            TitleUtils.sendTitle(winner, ChatColor.GOLD + "" + ChatColor.BOLD + "VICTORY!", "", 10, 60, 20);

            List<Entity> survivors = spawnedMobs.getOrDefault(winner.getUniqueId(), Collections.emptyList());
            survivors.stream().filter(Objects::nonNull).forEach(mobEntity -> {
                IBattleBeast beast = (IBattleBeast) ((CraftEntity) mobEntity).getHandle();
                Card card = beast.getCard();
                if (card != null) {
                    plugin.getLevelingManager().addExperience(card, EXP_PER_SURVIVOR, winner);
                    expGains.put(card.getDatabaseId(), EXP_PER_SURVIVOR);
                }
            });

            givePostBattleRewards(winner, winnerProfile, survivors.size());
        });
    }

    private void handleLoser(Player loser) {
        PlayerProfile loserProfile = plugin.getPlayerProfileManager().getProfile(loser.getUniqueId());
        if (loserProfile != null) {
            loserProfile.setElo(Math.max(0, loserProfile.getElo() - ELO_CHANGE));
        }
        Bukkit.getScheduler().runTask(plugin, () ->
            TitleUtils.sendTitle(loser, ChatColor.RED + "DEFEAT!", "", 10, 60, 20));
    }

    private void givePostBattleRewards(Player winner, PlayerProfile profile, int survivorCount) {
        int vialsToGive = Math.max(1, survivorCount);

        for (int i = 0; i < vialsToGive; i++) {
            new PlayerProfileDAO().addItemToVaultAsync(profile.getProfileId(), plugin.getVialManager().getRandomVial().getId(),
                    "VIAL", 1);
        }

        winner.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "REWARD! " + ChatColor.YELLOW +
                vialsToGive + " vial(s) added to your Vault!");

        if (new Random().nextDouble() < RARE_WEAPON_DROP_CHANCE) {
            new PlayerProfileDAO().addItemToVaultAsync(profile.getProfileId(), plugin.getWeaponManager().getRandomWeapon().getId(),
                    "WEAPON", 1);
            winner.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD +
                    "RARE DROP! " + ChatColor.YELLOW + "A new weapon has been added to your Vault!");
        }
    }

    private void cleanupScoreboardsAndBossBars() {
        PlayerScoreboardManager sbm = plugin.getPlayerScoreboardManager();
        getPlayers().forEach(player -> {
            sbm.removePlayerTeam(player, "friendly");
            sbm.removePlayerTeam(player, "hostile");
            plugin.getBossBarManager().removeBossBar(player);
        });
    }

    private void setupScoreboardTeams(List<Entity> team1, List<Entity> team2) {
        PlayerScoreboardManager sbm = plugin.getPlayerScoreboardManager();
        sbm.setPlayerTeam(player1, "friendly", ChatColor.BLUE, team1);
        sbm.setPlayerTeam(player1, "hostile", ChatColor.RED, team2);
        sbm.setPlayerTeam(player2, "friendly", ChatColor.BLUE, team2);
        sbm.setPlayerTeam(player2, "hostile", ChatColor.RED, team1);

        team1.forEach(mob -> mob.setGlowing(true));
        team2.forEach(mob -> mob.setGlowing(true));
    }

    private void autoPlaceRemainingCards(Player player) {
        List<Card> deck = decks.get(player.getUniqueId());
        if (deck == null) return;

        List<Entity> placedMobs = spawnedMobs.get(player.getUniqueId());
        Set<String> placedCardNames = placedMobs.stream()
                .map(mob -> (IBattleBeast) ((CraftEntity) mob).getHandle())
                .map(beast -> ChatColor.stripColor(beast.getCard().getTemplate().getDisplayName()))
                .collect(Collectors.toSet());

        deck.stream()
                .filter(card -> card != null && !placedCardNames.contains(ChatColor.stripColor(card.getTemplate()
                        .getDisplayName())))
                .forEach(card -> {
                    Location randomLoc = getRandomPlacementLocation(player.equals(player1));

                    Entity mob = plugin.getMobManager().spawnBattleCard(card, plotOrigin, randomLoc);
                    registerSpawnedMob(player.getUniqueId(), mob);
                    Bukkit.getScheduler().runTaskLater(plugin, () -> CombatUtils.forceHeadRotation(mob), 5L);
                });
    }

    private Location getRandomPlacementLocation(boolean isPlayer1) {
        Random rand = new Random();
        double centerX = plotOrigin.getX();
        double centerZ = plotOrigin.getZ();

        double randX = centerX + (rand.nextDouble() * PLACEMENT_RANDOM_X_RANGE - (PLACEMENT_RANDOM_X_RANGE / 2));
        double randZ;

        if (isPlayer1) {
            randZ = centerZ - (rand.nextDouble() * PLACEMENT_RANDOM_Z_RANGE);
        } else {
            randZ = centerZ + (rand.nextDouble() * PLACEMENT_RANDOM_Z_RANGE);
        }

        double y = world.getHighestBlockYAt((int)randX, (int)randZ) + 1.0;
        return new Location(world, randX, y, randZ);
    }

    public void updateTugOfWarBar() {
        double team1Health = calculateTeamHealth(player1.getUniqueId());
        double team2Health = calculateTeamHealth(player2.getUniqueId());

        double totalHealth = team1Health + team2Health;
        if (totalHealth == 0) return;

        float p1Progress = (float) (team1Health / totalHealth);

        BossBarManager bbm = plugin.getBossBarManager();
        String title = ChatColor.AQUA + "Your Team " + ChatColor.YELLOW + "vs " + ChatColor.RED + "Enemy Team";

        bbm.setBossBar(player1, title, p1Progress, BossBattle.BarColor.BLUE, BossBattle.BarStyle.PROGRESS);
        bbm.setBossBar(player2, title, 1.0f - p1Progress, BossBattle.BarColor.BLUE, BossBattle.BarStyle.PROGRESS);
    }

    private double calculateTeamHealth(UUID playerUUID) {
        List<Entity> mobs = spawnedMobs.get(playerUUID);
        if (mobs == null || mobs.isEmpty()) return 0.0;
        return mobs.stream()
                .filter(e -> e instanceof LivingEntity && !e.isDead())
                .mapToDouble(e -> ((LivingEntity) e).getHealth())
                .sum();
    }

    private void cleanupScoreboardAndBossBar() {
        PlayerScoreboardManager sbm = plugin.getPlayerScoreboardManager();
        getPlayers().stream().filter(Objects::nonNull).forEach(player -> {
            sbm.removePlayerTeam(player, "friendly");
            sbm.removePlayerTeam(player, "hostile");
            plugin.getBossBarManager().removeBossBar(player);
        });
    }

    @Override
    public List<Player> getPlayers() {
        return Arrays.asList(player1, player2);
    }

    @Override
    public void onProjectileHit(ProjectileHitEvent event) {}
}

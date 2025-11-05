package fr.arnaud.battlebeasts.game.arena.impl;

import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.game.arena.AbstractArena;
import fr.arnaud.battlebeasts.game.boss.AbstractBossController;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.managers.PlayerScoreboardManager;
import fr.arnaud.battlebeasts.managers.util.PlotManager;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.bosses.BossTemplate;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import fr.arnaud.battlebeasts.utils.HologramManager;
import fr.arnaud.battlebeasts.utils.TitleUtils;
import net.minecraft.server.v1_13_R2.BossBattle;
import net.minecraft.server.v1_13_R2.EntityArmorStand;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftLivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class BossArena extends AbstractArena {

    private static final int PLACEMENT_DURATION = 30;
    private static final long POST_BATTLE_TELEPORT_DELAY = 100L;

    private static final double PLAYER_SPAWN_Y_OFFSET = 1.0;
    private static final double PLAYER_SPAWN_Z_OFFSET = -15.0;
    private static final float PLAYER_SPAWN_YAW = 0f;
    private static final double PLACEMENT_RANDOM_RANGE = 20.0;
    private static final double CARD_PLACEMENT_Y_OFFSET = 1.0;

    private final Player player;
    private final String bossId;
    private LivingEntity bossEntity;
    private AbstractBossController bossController;
    private final List<Card> playerDeck;

    private static final UUID BOSS_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private BossBattle.BarColor bossBarColor = BossBattle.BarColor.RED;
    private ChatColor bossHighlightColor = ChatColor.RED;

    public BossArena(World world, PlotManager plotManager, Player player, String bossId) {
        super(world, plotManager);
        this.player = Objects.requireNonNull(player, "Player cannot be null");
        this.bossId = Objects.requireNonNull(bossId, "BossId cannot be null");

        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
        this.playerDeck = (profile != null) ? profile.getActiveDeck() : new ArrayList<>();
        if (profile == null) {
            plugin.getLogger().warning("Could not load deck for player " + player.getName() + " in boss arena " + arenaId);
        }

        spawnedMobs.put(player.getUniqueId(), new ArrayList<>());
        spawnedMobs.put(BOSS_UUID, new ArrayList<>());
    }

    @Override
    public void start() {
        Location playerSpawn = getCenterLocation().add(0, PLAYER_SPAWN_Y_OFFSET, PLAYER_SPAWN_Z_OFFSET);
        playerSpawn.setYaw(PLAYER_SPAWN_YAW);
        setupPlayer(player, playerSpawn);

        startPlacementPhase(PLACEMENT_DURATION);
    }

    @Override
    protected void startBattlePhase() {
        currentState = GameState.BATTLE;

        autoPlaceRemainingCards();

        BossTemplate bossTemplate = plugin.getBossManager().getTemplate(bossId);
        if (bossTemplate == null) {
            plugin.getLogger().severe("Failed to find boss template for ID: " + bossId);
            endBattle(player.getUniqueId(), BOSS_UUID);
            return;
        }

        this.bossController = plugin.getBossManager().createController(bossId);
        this.bossEntity = (LivingEntity) plugin.getBossManager().spawnBossEntity(bossId, getCenterLocation());

        if (bossController == null || bossEntity == null) {
            plugin.getLogger().severe("Failed to create controller or spawn entity for boss: " + bossId);
            endBattle(player.getUniqueId(), BOSS_UUID);
            return;
        }

        bossController.initialize(this, bossEntity);
        registerSpawnedMob(BOSS_UUID, bossEntity);

        player.getInventory().clear();

        List<Entity> playerMobs = getPlayerMobs();
        List<Entity> bossAndMinions = getBossMobs();

        playerMobs.forEach(mob -> ((IBattleBeast) ((CraftEntity) mob).getHandle()).setEnemyTargets(bossAndMinions));
        bossAndMinions.forEach(mob -> ((IBattleBeast) ((CraftEntity) mob).getHandle()).setEnemyTargets(playerMobs));

        setupScoreboardTeams(playerMobs, bossAndMinions);
        updateBossHealthBar();

        bossController.onStart();
    }

    @Override
    public boolean hasEveryonePlaced() {
        int deckSize = (int) playerDeck.stream().filter(Objects::nonNull).count();
        int placedCount = Optional.ofNullable(spawnedMobs.get(player.getUniqueId())).map(List::size).orElse(0);
        return placedCount >= deckSize;
    }

    @Override
    protected void checkForWinner(UUID losingOwner) {
        if (losingOwner.equals(BOSS_UUID)) {
            endBattle(player.getUniqueId(), BOSS_UUID);
        } else if (losingOwner.equals(player.getUniqueId())) {
            endBattle(BOSS_UUID, player.getUniqueId());
        }
    }

    private void setupPlayer(Player player, Location spawnPoint) {
        player.teleport(spawnPoint);
        player.getInventory().clear();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            player.setGameMode(GameMode.ADVENTURE);
            player.setAllowFlight(true);
            player.setFlying(true);

            if (playerDeck != null) {
                for (int i = 0; i < playerDeck.size(); i++) {
                    Card card = playerDeck.get(i);
                    if (card != null) {
                        player.getInventory().setItem(i, card.getTemplate().getItem());
                    }
                }
            }
        }, 10L);
    }

    @Override
    public void onCardPlace(PlayerInteractEvent event) {
        if (currentState != GameState.PLACEMENT || event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player eventPlayer = event.getPlayer();
        Block clickedBlock = event.getClickedBlock();
        ItemStack itemInHand = player.getInventory().getItemInHand();
        ItemMeta meta = itemInHand.getItemMeta();

        if (clickedBlock == null || itemInHand.getType() == Material.AIR || meta == null) return;

        event.setCancelled(true);

        String handItemName = ChatColor.stripColor(meta.getDisplayName());
        Card cardToPlace = playerDeck.stream()
                .filter(c -> c != null && ChatColor.stripColor(c.getTemplate().getDisplayName()).equals(handItemName))
                .findFirst()
                .orElse(null);

        if (cardToPlace == null) return;

        Location placementLoc = clickedBlock.getLocation().add(0.5, CARD_PLACEMENT_Y_OFFSET, 0.5);

        Entity mob = plugin.getMobManager().spawnBattleCard(cardToPlace, plotOrigin, placementLoc);
        registerSpawnedMob(eventPlayer.getUniqueId(), mob);

        player.getInventory().removeItem(itemInHand);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
    }

    @Override
    public void onDamageInArena(LivingEntity attacker, LivingEntity victim) {
        UUID victimOwner = getMobOwner(victim.getUniqueId());

        if (victimOwner == null) return;

        if (victim instanceof EntityArmorStand) {
            onMobDeath(victimOwner, victim);
            return;
        }

        if (victimOwner.equals(BOSS_UUID)) {
            double damageDealt = CombatUtils.applyCustomDamageToBoss(attacker, victim);
            updateBossHealthBar();
            if (bossController != null) {
                bossController.onDamageTaken(damageDealt);
            }
        } else {
            CombatUtils.applyCustomDamage(attacker, victim);
        }

        if (victim.isDead() || victim.getHealth() <= 0) {
            onMobDeath(victimOwner, victim);
        }
    }

    @Override
    public void onPlayerQuit(Player quitPlayer) {
        endBattle(BOSS_UUID, quitPlayer.getUniqueId());
    }

    @Override
    public void endBattle(UUID winnerUUID, UUID loserUUID) {
        if (currentState == GameState.FINISHED) return;
        currentState = GameState.FINISHED;

        if (bossController != null) bossController.onEnd();

        cleanupScoreboardAndBossBar();

        if (winnerUUID.equals(player.getUniqueId())) handleVictory();
        else TitleUtils.sendTitle(getPlayer(), ChatColor.RED + "" + ChatColor.BOLD + "DEFEAT!", "", 10, 60, 20);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                plugin.getLabManager().onPlayerJoin(player);
            }
            cleanUp();
        }, POST_BATTLE_TELEPORT_DELAY);
    }

    private void handleVictory() {
        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
        if (profile == null) return;

        TitleUtils.sendTitle(player, ChatColor.GOLD + "" + ChatColor.BOLD + "VICTORY!", "", 10, 60, 20);

        if (bossController != null) {
            bossController.onDefeat();
        }

        profile.addDefeatedBoss(bossId);
        new PlayerProfileDAO().addDefeatedBossAsync(profile.getProfileId(), bossId);

        BossTemplate template = plugin.getBossManager().getTemplate(bossId);
        if (template != null) {
            new PlayerProfileDAO().addItemToVaultAsync(profile.getProfileId(), template.getRewardEggId(), "EGG", 1);
            player.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "BOSS DEFEATED! " +
                    ChatColor.YELLOW + "A reward egg has been added to your Vault!");
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
        }
    }

    private void cleanupScoreboardAndBossBar() {
        PlayerScoreboardManager sbm = plugin.getPlayerScoreboardManager();
        sbm.removePlayerTeam(player, "friendly");
        sbm.removePlayerTeam(player, "hostile");
        plugin.getBossBarManager().removeBossBar(player);
    }

    public Player getPlayer() {
        return this.player;
    }

    public void broadcastMessage(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        for (Player p : getPlayers()) {
            if (p != null && p.isOnline()) {
                p.sendMessage(message);
            }
        }
    }

    public void setBossBarColor(BossBattle.BarColor bossBarColor) {
        this.bossBarColor = Objects.requireNonNull(bossBarColor, "BossBarColor cannot be null");
        updateBossHealthBar();
    }

    public void setBossHighlightColor(ChatColor bossHighlightColor) {
        this.bossHighlightColor = Objects.requireNonNull(bossHighlightColor, "BossHighlightColor cannot be null");
    }

    public void dealBossDamage(LivingEntity targetMob, double damage) {
        if (targetMob == null || targetMob.isDead() || damage <= 0) {
            return;
        }
        UUID owner = getMobOwner(targetMob.getUniqueId());
        if (owner == null || !owner.equals(player.getUniqueId())) {
            return;
        }

        CombatUtils.sendHurtAnimation(targetMob);
        HologramManager.createDamageIndicator(targetMob.getLocation(), damage, false);

        IBattleBeast targetBeast = (IBattleBeast) ((CraftLivingEntity) targetMob).getHandle();
        double newHealth = Math.max(0, targetBeast.getTrueCurrentHealth() - damage);
        targetBeast.setTrueCurrentHealth(newHealth);

        if (bossController != null) {
            bossController.onDamageDealt(damage);
        }
        CombatUtils.updateDisplayName(targetMob);

        if (newHealth <= 0) {
            targetMob.setHealth(0);
            onMobDeath(player.getUniqueId(), targetMob);
        }
    }

    private void setupScoreboardTeams(List<Entity> playerMobs, List<Entity> bossMobs) {
        PlayerScoreboardManager sbm = plugin.getPlayerScoreboardManager();
        sbm.setPlayerTeam(player, "friendly", ChatColor.BLUE, playerMobs);
        sbm.setPlayerTeam(player, "hostile", bossHighlightColor, bossMobs);

        playerMobs.forEach(mob -> mob.setGlowing(true));
        bossMobs.forEach(mob -> mob.setGlowing(true));
    }

    private void autoPlaceRemainingCards() {
        if (playerDeck == null) return;

        List<Entity> placedMobs = spawnedMobs.get(player.getUniqueId());
        if(placedMobs == null) return;

        Set<String> placedCardNames = new HashSet<>();
        for(Entity mob : placedMobs) {
            if (mob instanceof CraftEntity) {
                IBattleBeast beast = (IBattleBeast) ((CraftEntity) mob).getHandle();
                if(beast.getCard() != null) {
                    placedCardNames.add(ChatColor.stripColor(beast.getCard().getTemplate().getDisplayName()));
                }
            }
        }

        playerDeck.stream()
                .filter(card -> card != null && !placedCardNames.contains(ChatColor.stripColor(card.getTemplate().getDisplayName())))
                .forEach(card -> {
                    Location randomLoc = getRandomLocation();

                    Entity mob = plugin.getMobManager().spawnBattleCard(card, plotOrigin, randomLoc);

                    registerSpawnedMob(player.getUniqueId(), mob);
                });
    }

    public Location getRandomLocation() {
        Random rand = new Random();
        double centerX = plotOrigin.getX();
        double centerZ = plotOrigin.getZ();

        double randX = centerX + (rand.nextDouble() * PLACEMENT_RANDOM_RANGE - (PLACEMENT_RANDOM_RANGE / 2));
        double randZ = centerZ + (rand.nextDouble() * PLACEMENT_RANDOM_RANGE - (PLACEMENT_RANDOM_RANGE / 2));

        double y = world.getHighestBlockYAt((int)randX, (int)randZ) + 1.0;
        return new Location(world, randX, y, randZ);
    }

    private void updateBossHealthBar() {
        if (bossEntity == null || bossEntity.isDead()) return;

        float progress = (float) (bossEntity.getHealth() / bossEntity.getMaxHealth());
        BossTemplate template = plugin.getBossManager().getTemplate(bossId);
        String title = (template != null) ? template.getDisplayName() : "Boss";

        plugin.getBossBarManager().setBossBar(player, title, progress, bossBarColor, BossBattle.BarStyle.PROGRESS);
    }

    public void addTemporaryMob(LivingEntity minion) {
        registerSpawnedMob(BOSS_UUID, minion);

        List<Entity> playerMobs = getPlayerMobs();
        List<Entity> bossAndMinions = getBossMobs();
        playerMobs.stream().filter(Objects::nonNull).forEach(mob ->
                ((IBattleBeast) ((CraftEntity) mob).getHandle()).setEnemyTargets(bossAndMinions)
        );
    }

    public List<Entity> getPlayerMobs() {
        return spawnedMobs.getOrDefault(player.getUniqueId(), Collections.emptyList());
    }

    public List<Entity> getBossMobs() {
        return spawnedMobs.getOrDefault(BOSS_UUID, Collections.emptyList());
    }

    @Override
    public List<Player> getPlayers() {
        return Collections.singletonList(player);
    }

    @Override
    public void onProjectileHit(ProjectileHitEvent event) {}
}
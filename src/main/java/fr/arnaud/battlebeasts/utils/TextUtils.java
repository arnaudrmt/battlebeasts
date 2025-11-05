package fr.arnaud.battlebeasts.utils;

public class TextUtils {
    
    public static String capitalizeFirstLetter(String text) {
        return text.substring(0, 1) + text.substring(1, text.length()).toLowerCase();
    }
}

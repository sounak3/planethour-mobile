package com.sounaks.planethour;

import android.app.AlertDialog;
import android.content.Context;

/** Shared about dialog used from schedule rows and the animated planet view. */
final class PlanetInfoDialog {
    private PlanetInfoDialog() {}

    static void show(Context context, String title, String name) {
        AlertDialog dialog = new AlertDialog.Builder(context).setTitle(title)
                .setMessage(description(name))
                .setPositiveButton("Close", null)
                .create();
        DialogTheme.show(context, dialog);
    }

    static String description(String name) {
        if ("Saturn".equalsIgnoreCase(name)) return "Saturn is associated with discipline, patience, boundaries, organization, and long-term work.";
        if ("Jupiter".equalsIgnoreCase(name)) return "Jupiter is associated with expansion, opportunity, higher learning, wisdom, and generosity.";
        if ("Mars".equalsIgnoreCase(name)) return "Mars is associated with energy, courage, initiative, protection, and decisive action.";
        if ("Sun".equalsIgnoreCase(name)) return "The Sun is associated with vitality, creativity, authority, recognition, and self-expression.";
        if ("Venus".equalsIgnoreCase(name)) return "Venus is associated with harmony, relationships, art, beauty, and pleasure.";
        if ("Mercury".equalsIgnoreCase(name)) return "Mercury is associated with communication, learning, thought, travel, and paperwork.";
        if ("Moon".equalsIgnoreCase(name)) return "The Moon is associated with emotions, nurturing, change, compassion, and the public.";
        if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains("rahu")) return "Rahu is associated with strong desire, ambition, unconventional paths, and intense worldly focus.";
        if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains("gulika")) return "Gulika is associated with repetition, persistence, Saturn, and work that requires patience.";
        if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains("ketu")) return "Ketu is associated with detachment, introspection, and spiritual insight.";
        if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains("yama")) return "Yamakantaka is associated with restraint, endings, and careful timing.";
        return "Planet details are not available for this period.";
    }
}

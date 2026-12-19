package cc.holey.linenotificationenhancer;

import android.content.Context;

/** Drawables for the notification mode icon style setting; Mute always uses a crossed-out bell. */
final class ModeIcons {
    static final String KEY = "mode_icon_style";
    static final String POSITION_KEY = "mode_icon_position";
    private ModeIcons() { }

    static String style(Context context) {
        return ModeIconStyles.validOrDefault(AppState.prefs(context).getString(KEY, ModeIconStyles.DEFAULT));
    }

    static String position(Context context) {
        return ModeIconPositions.validOrDefault(AppState.prefs(context).getString(POSITION_KEY, ModeIconPositions.DEFAULT));
    }

    static String menuMotion(Context context) {
        return ModeMenuMotions.validOrDefault(AppState.prefs(context).getString(ModeMenuMotions.KEY, ModeMenuMotions.DEFAULT));
    }

    static int menuMotionLabel(String motion) {
        switch (ModeMenuMotions.validOrDefault(motion)) {
            case ModeMenuMotions.SCROLL: return R.string.mode_menu_motion_scroll;
            case ModeMenuMotions.STAY: return R.string.mode_menu_motion_stay;
            default: return R.string.mode_menu_motion_float;
        }
    }

    static int positionLabel(String position) {
        switch (ModeIconPositions.validOrDefault(position)) {
            case ModeIconPositions.BESIDE_TIME: return R.string.mode_icon_position_beside_time;
            case ModeIconPositions.TIME_AFTER_ICON: return R.string.mode_icon_position_time_after_icon;
            case ModeIconPositions.BEFORE_NAME: return R.string.mode_icon_position_before_name;
            case ModeIconPositions.BEFORE_NAME_INDENTED: return R.string.mode_icon_position_before_name_indented;
            case ModeIconPositions.TIME_COLUMN: return R.string.mode_icon_position_time_column;
            default: return R.string.mode_icon_position_after_name;
        }
    }

    /** Returns the icon for AppState.MODE_POPUP, MODE_NO_POPUP, or MODE_MUTE in the current style. */
    static int icon(Context context, int mode) { return icon(style(context), mode); }

    static int icon(String style, int mode) {
        if (mode == AppState.MODE_MUTE) return R.drawable.ic_mode_mute;
        boolean popup = mode != AppState.MODE_NO_POPUP;
        switch (ModeIconStyles.validOrDefault(style)) {
            case ModeIconStyles.BELL: return popup ? R.drawable.ic_mode_popup_bell : R.drawable.ic_mode_no_popup_bell;
            case ModeIconStyles.BELL_BADGE: return popup ? R.drawable.ic_mode_popup_bell_badge : R.drawable.ic_mode_no_popup_bell_badge;
            case ModeIconStyles.FILLED_BELL: return popup ? R.drawable.ic_mode_popup_filled_bell : R.drawable.ic_mode_no_popup_filled_bell;
            case ModeIconStyles.BUBBLE: return popup ? R.drawable.ic_mode_popup_bubble : R.drawable.ic_mode_no_popup_bubble;
            case ModeIconStyles.BUBBLE_MARK: return popup ? R.drawable.ic_mode_popup_bubble_mark : R.drawable.ic_mode_no_popup_bubble_mark;
            case ModeIconStyles.BANNER: return popup ? R.drawable.ic_mode_popup_banner : R.drawable.ic_mode_no_popup_banner;
            case ModeIconStyles.EYE: return popup ? R.drawable.ic_mode_popup_eye : R.drawable.ic_mode_no_popup_eye;
            case ModeIconStyles.BOX: return popup ? R.drawable.ic_mode_popup_box : R.drawable.ic_mode_no_popup_box;
            case ModeIconStyles.TRAY: return popup ? R.drawable.ic_mode_popup_tray : R.drawable.ic_mode_no_popup_tray;
            default: return popup ? R.drawable.ic_mode_popup_phone : R.drawable.ic_mode_no_popup_phone;
        }
    }

    static int label(String style) {
        switch (ModeIconStyles.validOrDefault(style)) {
            case ModeIconStyles.BELL: return R.string.mode_icons_bell;
            case ModeIconStyles.BELL_BADGE: return R.string.mode_icons_bell_badge;
            case ModeIconStyles.FILLED_BELL: return R.string.mode_icons_filled_bell;
            case ModeIconStyles.BUBBLE: return R.string.mode_icons_bubble;
            case ModeIconStyles.BUBBLE_MARK: return R.string.mode_icons_bubble_mark;
            case ModeIconStyles.BANNER: return R.string.mode_icons_banner;
            case ModeIconStyles.EYE: return R.string.mode_icons_eye;
            case ModeIconStyles.BOX: return R.string.mode_icons_box;
            case ModeIconStyles.TRAY: return R.string.mode_icons_tray;
            default: return R.string.mode_icons_phone;
        }
    }
}

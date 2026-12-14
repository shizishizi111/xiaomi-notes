package net.micode.notes.ui;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

/**
 * Android 11+ (API 30+) 与 Android 15/16 Edge-to-Edge 窗口安全区内边距适配工具类。
 * <p>
 * 在 {@code targetSdk = 36} 环境下系统默认启用全屏 Edge-to-Edge 绘制，本工具通过监听
 * {@link WindowInsets} 为 Activity 的系统栏（状态栏、导航栏）与软键盘（IME）动态注入内边距，
 * 并设置浅色系统栏外观（深色状态栏图标），避免顶部 ActionBar 与底部悬浮按钮或列表被系统栏遮挡。
 */
public final class WindowInsetsHelper {

    private WindowInsetsHelper() {
    }

    /**
     * 为指定 Activity 绑定系统栏与软键盘的安全区内边距监听。
     *
     * @param activity 需要适配安全区的 Activity 实例
     */
    public static void applySystemBarInsets(final Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return;
        }
        final WindowInsetsController controller = activity.getWindow().getInsetsController();
        if (controller != null) {
            final int lightMask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance(lightMask, lightMask);
        }
        final View contentView = activity.findViewById(android.R.id.content);
        if (contentView == null) {
            return;
        }
        final View target = resolveTargetView(contentView);
        target.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(final View v, final WindowInsets insets) {
                final Insets sysBars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                v.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom);
                return WindowInsets.CONSUMED;
            }
        });
        target.requestApplyInsets();
    }

    private static View resolveTargetView(final View contentView) {
        if (contentView.getParent() instanceof ViewGroup) {
            final ViewGroup parent = (ViewGroup) contentView.getParent();
            if (!(parent.getParent() instanceof ViewGroup)) {
                return contentView;
            }
            return parent;
        }
        return contentView;
    }
}

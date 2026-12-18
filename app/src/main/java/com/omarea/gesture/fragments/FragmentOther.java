package com.omarea.gesture.fragments;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Checkable;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.omarea.gesture.AdbProcessExtractor;
import com.omarea.gesture.DialogAppSwitchExclusive;
import com.omarea.gesture.Gesture;
import com.omarea.gesture.R;
import com.omarea.gesture.SpfConfig;
import com.omarea.gesture.StartActivity;
import com.omarea.gesture.shell.KeepShellPublic;

public class FragmentOther extends FragmentSettingsBase {
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.gesture_settings_other, container, false);
    }

    @Override
    public void onResume() {
        super.onResume();
        final Activity activity = getActivity();

        final PackageManager p = activity.getPackageManager();
        try {
            PackageInfo packageInfo = p.getPackageInfo(activity.getPackageName(), 0);
            ((TextView) activity.findViewById(R.id.current_version)).setText(
                    getString(R.string.current_version) + packageInfo.versionName);
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        final ComponentName startActivity = new ComponentName(activity.getApplicationContext(), StartActivity.class);
        final CompoundButton hide_start_icon = activity.findViewById(R.id.hide_start_icon);
        hide_start_icon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    if (hide_start_icon.isChecked()) {
                        p.setComponentEnabledSetting(startActivity, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
                    } else {
                        p.setComponentEnabledSetting(startActivity, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
                    }
                } catch (Exception ex) {
                    Toast.makeText(v.getContext(), ex.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });

        int activityState = p.getComponentEnabledSetting(startActivity);
        hide_start_icon.setChecked(activityState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED && activityState != PackageManager.COMPONENT_ENABLED_STATE_DEFAULT);

        bindCheckable(R.id.game_optimization, SpfConfig.GAME_OPTIMIZATION, SpfConfig.GAME_OPTIMIZATION_DEFAULT);
        bindCheckable(R.id.low_power, SpfConfig.LOW_POWER_MODE, SpfConfig.LOW_POWER_MODE_DEFAULT);
        ((CompoundButton)activity.findViewById(R.id.window_watch)).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (!isChecked) {
                    try {
                        Intent intent = new Intent(getString(R.string.app_switch_changed));
                        activity.sendBroadcast(intent);
                    } catch (Exception ignored) {
                    }
                }
            }
        });
        bindCheckable(R.id.window_watch, SpfConfig.WINDOW_WATCH, SpfConfig.WINDOW_WATCH_DEFAULT);

        activity.findViewById(R.id.back_home_animation).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
            homeAnimationPicker(SpfConfig.BACK_HOME_ANIMATION);
            }
        });
        activity.findViewById(R.id.app_switch_animation).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
            homeAnimationPicker(SpfConfig.APP_SWITCH_ANIMATION);
            }
        });

        setHomeAnimationText();

        // 使用ROOT获取最近任务
        Switch root_get_recents = activity.findViewById(R.id.root_get_recents);
        root_get_recents.setChecked(config.getBoolean(SpfConfig.ROOT, SpfConfig.ROOT_DEFAULT));
        root_get_recents.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
            Checkable ele = (Checkable) v;
            if (ele.isChecked()) {
                if (KeepShellPublic.checkRoot()) {
                    config.edit().putBoolean(SpfConfig.ROOT, true).apply();
                    new AdbProcessExtractor().updateAdbProcessState(getActivity(), true);
                    restartService();
                } else {
                    ele.setChecked(false);
                    Gesture.toast(getString(R.string.no_root), Toast.LENGTH_SHORT);
                }
            } else {
                config.edit().putBoolean(SpfConfig.ROOT, false).apply();
                restartService();
            }
            }
        });

        // 跳过切换
        getActivity().findViewById(R.id.app_switch_exclusive).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
            new DialogAppSwitchExclusive().openDialog(getActivity());
            }
        });

        updateView();
    }

    private void updateView() {
        setHomeAnimationText();
    }

    @Override
    protected void restartService() {
        updateView();

        super.restartService();
    }

    private void homeAnimationPicker(final String Key) {
        String[] options = new String[]{getString(R.string.animation_mode_default), getString(R.string.animation_mode_basic), getString(R.string.animation_mode_custom)};
        new AlertDialog.Builder(getActivity()).setTitle(R.string.animation_mode)
                .setSingleChoiceItems(options,
                        config.getInt(Key, SpfConfig.ANIMATION_DEFAULT),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                config.edit().putInt(Key, which).apply();
                                restartService();
                                dialog.dismiss();
                            }
                        })
                .create()
                .show();
    }

    private String animationName (int value) {
        switch (value) {
            case SpfConfig.ANIMATION_DEFAULT: {
                return getString(R.string.animation_mode_default);
            }
            case SpfConfig.ANIMATION_BASIC: {
                return getString(R.string.animation_mode_basic);
            }
            case SpfConfig.ANIMATION_CUSTOM: {
                return getString(R.string.animation_mode_custom);
            }
        }
        return "";
    }

    private void setHomeAnimationText() {
        ((Button)(getActivity().findViewById(R.id.back_home_animation)))
                .setText(animationName(config.getInt(SpfConfig.BACK_HOME_ANIMATION, SpfConfig.ANIMATION_DEFAULT)));
        ((Button)(getActivity().findViewById(R.id.app_switch_animation)))
                .setText(animationName(config.getInt(SpfConfig.APP_SWITCH_ANIMATION, SpfConfig.ANIMATION_DEFAULT)));
    }
}

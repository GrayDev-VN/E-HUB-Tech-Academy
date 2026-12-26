package com.ehub.mapper.settings;

import com.ehub.dto.settings.AppSettingsResponse;
import com.ehub.dto.settings.SettingResponse;
import com.ehub.entity.settings.AppSetting;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.springframework.stereotype.Component;

@Component
public class AppSettingsMapper {
    public static final String WELCOME_EMAIL = "welcomeEmail";
    public static final String PASSWORD_RESET_MINUTES = "passwordResetMinutes";

    public AppSettingsResponse toResponse(Iterable<AppSetting> settings) {
        Map<String, String> values = StreamSupport.stream(settings.spliterator(), false)
                .collect(Collectors.toMap(AppSetting::getKey, AppSetting::getValue));
        return new AppSettingsResponse(
                Boolean.parseBoolean(values.getOrDefault(WELCOME_EMAIL, "true")),
                Integer.parseInt(values.getOrDefault(PASSWORD_RESET_MINUTES, "30")));
    }

    public SettingResponse toSettingResponse(AppSetting setting) {
        return new SettingResponse(setting.getKey(), setting.getValue(), setting.getValueType());
    }
}

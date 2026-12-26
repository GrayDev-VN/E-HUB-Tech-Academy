package com.ehub.service.settings;

import static com.ehub.mapper.settings.AppSettingsMapper.PASSWORD_RESET_MINUTES;
import static com.ehub.mapper.settings.AppSettingsMapper.WELCOME_EMAIL;

import com.ehub.dto.settings.AppSettingsResponse;
import com.ehub.dto.settings.UpdateAppSettingsRequest;
import com.ehub.dto.settings.SettingResponse;
import com.ehub.mapper.settings.AppSettingsMapper;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.settings.AppSettingsRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AppSettingsService {
    private final AppSettingsRepository repository;
    private final AppSettingsMapper mapper;

    @Transactional(readOnly = true)
    public AppSettingsResponse get() {
        return mapper.toResponse(repository.findAllById(List.of(WELCOME_EMAIL, PASSWORD_RESET_MINUTES)));
    }

    @Transactional
    public AppSettingsResponse update(UUID actor, UpdateAppSettingsRequest request) {
        repository.upsert(WELCOME_EMAIL, request.welcomeEmail().toString(), "BOOLEAN", actor);
        repository.upsert(PASSWORD_RESET_MINUTES, request.passwordResetMinutes().toString(), "INTEGER", actor);
        return get();
    }

    @Transactional
    public SettingResponse update(UUID actor, String key, String value) {
        String normalizedValue;
        String valueType;
        if (WELCOME_EMAIL.equals(key)) {
            if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
                throw new BaseException(ErrorCode.APP_SETTING_INVALID);
            }
            normalizedValue = value.toLowerCase(Locale.ROOT);
            valueType = "BOOLEAN";
        } else if (PASSWORD_RESET_MINUTES.equals(key)) {
            try {
                int minutes = Integer.parseInt(value);
                if (minutes < 15 || minutes > 60) throw new NumberFormatException();
                normalizedValue = Integer.toString(minutes);
            } catch (NumberFormatException exception) {
                throw new BaseException(ErrorCode.APP_SETTING_INVALID);
            }
            valueType = "INTEGER";
        } else {
            throw new BaseException(ErrorCode.APP_SETTING_INVALID);
        }

        repository.upsert(key, normalizedValue, valueType, actor);
        return mapper.toSettingResponse(repository.findById(key)
                .orElseThrow(() -> new IllegalStateException("Updated setting was not found")));
    }
}

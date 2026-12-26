package com.ehub.repository.settings;

import com.ehub.entity.settings.AppSetting;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppSettingsRepository extends JpaRepository<AppSetting, String> {
    @Modifying
    @Query(value = """
            INSERT INTO app_settings (key, value, value_type, updated_by)
            VALUES (:key, :value, :valueType, :actor)
            ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value,
                value_type = EXCLUDED.value_type, updated_by = EXCLUDED.updated_by, updated_at = now()
            """, nativeQuery = true)
    void upsert(@Param("key") String key, @Param("value") String value,
                @Param("valueType") String valueType, @Param("actor") UUID actor);
}

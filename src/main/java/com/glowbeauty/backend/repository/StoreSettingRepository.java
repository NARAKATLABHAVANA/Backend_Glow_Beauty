package com.glowbeauty.backend.repository;

import com.glowbeauty.backend.entity.StoreSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreSettingRepository extends JpaRepository<StoreSetting, String> {
}

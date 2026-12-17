package com.lawding.appversion.repository;

import com.lawding.appversion.model.AppVersion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 앱 버전 정책 저장소 (DynamoDB getItem/putItem/deleteItem → JPA)
 * 기존 메서드 시그니처(findByPlatform/scanAll/save/delete)를 그대로 유지한다.
 */
public interface AppVersionRepository extends JpaRepository<AppVersion, String> {

    Optional<AppVersion> findByPlatform(String platform);

    default List<AppVersion> scanAll() {
        return findAll();
    }

    default void delete(String platform) {
        deleteById(platform);
    }
}

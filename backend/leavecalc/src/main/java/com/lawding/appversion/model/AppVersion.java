package com.lawding.appversion.model;

import com.lawding.appversion.util.VersionComparator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 앱 버전 정책 (기존 DynamoDB `app_version_policy` 테이블 → PostgreSQL `app_version_policy`)
 * PK: platform (VARCHAR(20), iOS / Android)
 * updated_at 은 스키마와 동일하게 ISO_OFFSET_DATE_TIME 문자열(VARCHAR(40))로 유지한다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "app_version_policy")
public class AppVersion {

    @Id
    @Column(name = "platform", length = 20, nullable = false)
    private String platform; // iOS, Android

    @Column(name = "current_version", length = 30)
    private String currentVersion;

    @Column(name = "minimum_version", length = 30)
    private String minimumVersion;

    @Column(name = "update_message", length = 1000)
    private String updateMessage;

    @Column(name = "download_url", length = 500)
    private String downloadUrl;

    @Column(name = "updated_at", length = 40)
    private String updatedAt;

    private String nowKst() {
        return ZonedDateTime.now(ZoneId.of("Asia/Seoul"))
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    public static AppVersion create(String platform, String currentVersion, String minimumVersion,
        String updateMessage, String downloadUrl) {
        AppVersion appVersion = new AppVersion();
        appVersion.platform = platform;
        appVersion.currentVersion = currentVersion;
        appVersion.changeMinimumVersion(minimumVersion);
        appVersion.updateMessage = updateMessage;
        appVersion.downloadUrl = downloadUrl;
        appVersion.updatedAt = appVersion.nowKst();
        return appVersion;
    }

    public void changeCurrentVersion(String version) {
        this.currentVersion = version;
        this.updatedAt = nowKst();
    }

    public void changeMinimumVersion(String version) {
        if (VersionComparator.compare(version, this.currentVersion) > 0) {
            throw new IllegalArgumentException(
                "minimumVersion(" + version +
                ")은 currentVersion(" + this.currentVersion +
                ")보다 클 수 없습니다."
            );
        }
        this.minimumVersion = version;
        this.updatedAt = nowKst();
    }

    public void changeUpdateMessage(String message) {
        this.updateMessage = message;
        this.updatedAt = nowKst();
    }

    public void changeDownloadUrl(String url) {
        this.downloadUrl = url;
        this.updatedAt = nowKst();
    }

}

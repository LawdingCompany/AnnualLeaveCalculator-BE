package com.lawding.stats.repository;

import com.lawding.stats.model.DailyUser;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 일별 방문자 집계 저장소 (DynamoDB scan → JPA)
 */
public interface DailyUserRepository extends JpaRepository<DailyUser, String> {

    default List<DailyUser> scanAll() {
        return findAll();
    }
}

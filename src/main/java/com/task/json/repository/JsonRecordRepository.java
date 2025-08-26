package com.task.json.repository;

import com.task.json.entity.JsonRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for accessing and managing JSON dataset records.
 */
@Repository
public interface JsonRecordRepository extends JpaRepository<JsonRecord, Long> {

    /**
     * Find a JSON dataset by its unique dataset name.
     *
     * @param datasetName the name of the dataset
     * @return an Optional containing the dataset if found
     */
    Optional<JsonRecord> findByDatasetName(String datasetName);
}

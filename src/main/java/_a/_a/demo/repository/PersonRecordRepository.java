package _a._a.demo.repository;

import _a._a.demo.entity.PersonRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonRecordRepository extends JpaRepository<PersonRecord, String> {
    Optional<PersonRecord> findByEmail(String email);
}

package co.janpjear.cqrs.persistence.repository;

import co.janpjear.cqrs.persistence.entity.Checkin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CheckinRepository extends JpaRepository<Checkin, String> {
}

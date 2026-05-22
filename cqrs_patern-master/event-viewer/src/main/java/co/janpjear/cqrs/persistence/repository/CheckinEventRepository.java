package co.janpjear.cqrs.persistence.repository;

import co.janpjear.cqrs.persistence.entity.CheckinEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CheckinEventRepository extends MongoRepository<CheckinEvent, String> {

    List<CheckinEvent> findByCiudad(String ciudad);

    List<CheckinEvent> findByTipo(String tipo);

    List<CheckinEvent> findByPuerta(Short puerta);
}

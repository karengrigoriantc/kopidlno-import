package cz.trixi.kopidlno.kopidlnoimport.repository;

import cz.trixi.kopidlno.kopidlnoimport.entity.Municipality;
import cz.trixi.kopidlno.kopidlnoimport.entity.MunicipalityPart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface MunicipalityPartRepository extends JpaRepository<MunicipalityPart, UUID> {
    Optional<MunicipalityPart> findByCode(String code);

    void deleteAllByMunicipality(Municipality municipality);
}
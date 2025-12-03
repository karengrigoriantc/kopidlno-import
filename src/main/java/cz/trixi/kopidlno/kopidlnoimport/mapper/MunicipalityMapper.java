package cz.trixi.kopidlno.kopidlnoimport.mapper;

import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityPartDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.MunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.MunicipalityPartDto;
import cz.trixi.kopidlno.kopidlnoimport.entity.Municipality;
import cz.trixi.kopidlno.kopidlnoimport.entity.MunicipalityPart;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface MunicipalityMapper {

    MunicipalityDto toDto(Municipality entity);

    @Mapping(source = "municipality.code", target = "municipalityCode")
    MunicipalityPartDto toDto(MunicipalityPart entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Municipality toEntity(ImportMunicipalityDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "municipality", ignore = true)
    MunicipalityPart toEntity(ImportMunicipalityPartDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(ImportMunicipalityDto dto, @MappingTarget Municipality entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "municipality", ignore = true)
    void updateEntity(ImportMunicipalityPartDto dto, @MappingTarget MunicipalityPart entity);
}
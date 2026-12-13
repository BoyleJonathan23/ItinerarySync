package com.jonathanboyle.itinerarysync.Network;

import com.jonathanboyle.itinerarysync.Entities.Excursion;
import com.jonathanboyle.itinerarysync.Entities.Vacation;
import com.jonathanboyle.itinerarysync.UI.DateUtils;

public class ItineraryMapper {

    //Room Entity (MM/dd/yyyy) -> Retrofit DTO (YYY-MM-DD)
    public static VacationDto toDto(Vacation entity) {
        VacationDto dto = new VacationDto();
        // Only send ID if updating an existing server record (avoid sending 0 for new rows)
        if (entity.getId() > 0) {
            dto.setId((long) entity.getId());
        }
        dto.setTitle(entity.getTitle());
        dto.setHotel(entity.getHotel());
        dto.setStartDate(DateUtils.toIsoDate(entity.getStartDate()));
        dto.setEndDate(DateUtils.toIsoDate(entity.getEndDate()));
        return dto;
    }

    // Retrofit DTO ("YYYY-MM-DD") -> Room Entity ("MM/dd/yyyy")
    public static Vacation toEntity(VacationDto dto) {
        int id = (dto.getId() != null) ? dto.getId().intValue() : 0;
        return new Vacation(
                id,
                dto.getTitle(),
                dto.getHotel(),
                DateUtils.fromIsoDate(dto.getStartDate()),
                DateUtils.fromIsoDate(dto.getEndDate())
        );
    }

    // Room Excursion ("MM/dd/yyyy") -> Retrofit DTO ("YYYY-MM-DD")
    public static ExcursionDto toDto(Excursion entity) {
        ExcursionDto dto = new ExcursionDto();
        if (entity.getId() > 0) {
            dto.setId((long) entity.getId());
        }
        dto.setTitle(entity.getTitle());
        dto.setDate(DateUtils.toIsoDate(entity.getStartDate()));
        return dto;
    }

    // Retrofit DTO ("YYYY-MM-DD") -> Room Excursion ("MM/dd/yyyy")
    public static Excursion toEntity(ExcursionDto dto, int vacationId) {
        int id = (dto.getId() != null) ? dto.getId().intValue() : 0;
        return new Excursion(
                id,
                dto.getTitle(),
                DateUtils.fromIsoDate(dto.getDate()),
                vacationId
        );
    }
}

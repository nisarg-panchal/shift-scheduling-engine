package com.flightcentre.scheduling.web.dto;

import com.flightcentre.scheduling.service.AutoAssignService;

import java.util.List;

public final class AutoAssignDtos {

    private AutoAssignDtos() {}

    public record Response(
            int slotsRequested,
            int slotsFilled,
            List<ScheduleDtos.AssignmentDto> newAssignments,
            ScheduleDtos.FullResponse updatedSchedule) {

        public static Response of(AutoAssignService.AutoAssignResult result,
                                  ScheduleDtos.FullResponse updatedSchedule) {
            return new Response(
                    result.slotsRequested(),
                    result.slotsFilled(),
                    result.newAssignments().stream().map(ScheduleDtos.AssignmentDto::from).toList(),
                    updatedSchedule);
        }
    }
}

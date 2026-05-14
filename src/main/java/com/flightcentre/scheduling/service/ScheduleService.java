package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.domain.Schedule;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import org.springframework.stereotype.Service;

@Service
public class ScheduleService {

    private final ScheduleRepository schedules;

    public ScheduleService(ScheduleRepository schedules) {
        this.schedules = schedules;
    }

    public Schedule create(Schedule draft) {
        String id = draft.id() != null && !draft.id().isBlank()
                ? draft.id()
                : schedules.nextId();
        Schedule toSave = new Schedule(id, draft.name(), draft.startDate(), draft.endDate());
        return schedules.save(toSave);
    }

    public Schedule get(String id) {
        return schedules.findById(id)
                .orElseThrow(() -> NotFoundException.of("Schedule", id));
    }
}

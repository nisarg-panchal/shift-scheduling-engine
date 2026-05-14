package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ShiftService {

    private final ShiftRepository shifts;
    private final ScheduleRepository schedules;

    public ShiftService(ShiftRepository shifts, ScheduleRepository schedules) {
        this.shifts = shifts;
        this.schedules = schedules;
    }

    public Shift create(Shift draft) {
        if (!schedules.existsById(draft.scheduleId())) {
            throw NotFoundException.of("Schedule", draft.scheduleId());
        }
        String id = draft.id() != null && !draft.id().isBlank()
                ? draft.id()
                : shifts.nextId();
        Shift toSave = new Shift(
                id,
                draft.scheduleId(),
                draft.startDatetime(),
                draft.endDatetime(),
                draft.location(),
                draft.requiredHeadcount(),
                draft.requiredSkills());
        return shifts.save(toSave);
    }

    public Shift get(String id) {
        return shifts.findById(id)
                .orElseThrow(() -> NotFoundException.of("Shift", id));
    }

    public List<Shift> listByScheduleId(String scheduleId) {
        if (!schedules.existsById(scheduleId)) {
            throw NotFoundException.of("Schedule", scheduleId);
        }
        return shifts.findByScheduleId(scheduleId);
    }
}

package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.AvailabilityWindow;
import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AvailabilityRuleTest {

    private final AvailabilityRule rule = new AvailabilityRule();

    private final List<AvailabilityWindow> monFriDaytime = List.of(
            new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(6, 0), LocalTime.of(22, 0)),
            new AvailabilityWindow(DayOfWeek.TUESDAY, LocalTime.of(6, 0), LocalTime.of(22, 0)),
            new AvailabilityWindow(DayOfWeek.WEDNESDAY, LocalTime.of(6, 0), LocalTime.of(22, 0)),
            new AvailabilityWindow(DayOfWeek.THURSDAY, LocalTime.of(6, 0), LocalTime.of(22, 0)),
            new AvailabilityWindow(DayOfWeek.FRIDAY, LocalTime.of(6, 0), LocalTime.of(22, 0)));

    @Test
    @DisplayName("shift Mon 06:00-14:00 fits within Mon 06:00-22:00 window")
    void shiftWithinWindow() {
        Employee alice = TestFixtures.employee("emp-01", "Alice", 40, Set.of(), monFriDaytime);
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-01")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("Saturday shift fails employee with Mon-Fri-only availability")
    void wrongDayOfWeek() {
        Employee alice = TestFixtures.employee("emp-01", "Alice", 40, Set.of(), monFriDaytime);
        Shift saturday = TestFixtures.shift("shf-sat",
                TestFixtures.at(5, 8, 0), TestFixtures.at(5, 16, 0));

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(saturday),
                List.of(TestFixtures.assign("shf-sat", "emp-01")));

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.rule()).isEqualTo("AVAILABILITY_VIOLATION");
        assertThat(v.affectedEmployeeId()).isEqualTo("emp-01");
        assertThat(v.affectedShiftIds()).containsExactly("shf-sat");
    }

    @Test
    @DisplayName("shift extending past the window's endTime is rejected")
    void shiftExceedsEndTime() {
        Employee alice = TestFixtures.employee("emp-01", "Alice", 40, Set.of(), monFriDaytime);
        Shift latenight = TestFixtures.shift("shf-late",
                TestFixtures.monAt(20, 0), TestFixtures.monAt(23, 0));

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(latenight),
                List.of(TestFixtures.assign("shf-late", "emp-01")));

        assertThat(rule.evaluate(ctx)).hasSize(1);
    }

    @Test
    @DisplayName("overnight shift Tue 22:00-Wed 06:00 needs windows on both days")
    void overnightShiftRequiresMultipleWindows() {
        Employee evaNightOnly = TestFixtures.employee("emp-05", "Eva", 20, Set.of(), List.of(
                new AvailabilityWindow(DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.MAX),
                new AvailabilityWindow(DayOfWeek.WEDNESDAY, LocalTime.of(0, 0), LocalTime.of(6, 0))));
        Shift overnight = TestFixtures.shift("shf-night",
                TestFixtures.at(1, 22, 0), TestFixtures.at(2, 6, 0));

        var ctx = TestFixtures.context(
                List.of(evaNightOnly),
                List.of(overnight),
                List.of(TestFixtures.assign("shf-night", "emp-05")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("overnight shift with only one of the two required windows fails")
    void overnightShiftMissingWednesdayWindow() {
        Employee evaPartial = TestFixtures.employee("emp-05", "Eva", 20, Set.of(), List.of(
                new AvailabilityWindow(DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.MAX)));
        Shift overnight = TestFixtures.shift("shf-night",
                TestFixtures.at(1, 22, 0), TestFixtures.at(2, 6, 0));

        var ctx = TestFixtures.context(
                List.of(evaPartial),
                List.of(overnight),
                List.of(TestFixtures.assign("shf-night", "emp-05")));

        assertThat(rule.evaluate(ctx)).hasSize(1);
    }
}

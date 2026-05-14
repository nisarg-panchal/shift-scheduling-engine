package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class WeeklyHoursRuleTest {

    private final WeeklyHoursRule rule = new WeeklyHoursRule();

    @Test
    @DisplayName("part-time 20h cap is breached by two 12h shifts (24h) in the same week")
    void detectsOverCapacity() {
        Employee carol = TestFixtures.employee("emp-03", "Carol",
                20, Set.of(), TestFixtures.weekdayWindows(java.time.LocalTime.MIN, java.time.LocalTime.MAX));
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(6, 0), TestFixtures.monAt(18, 0));
        Shift wed = TestFixtures.shift("shf-wed", TestFixtures.at(2, 6, 0), TestFixtures.at(2, 18, 0));

        var ctx = TestFixtures.context(
                List.of(carol),
                List.of(mon, wed),
                List.of(TestFixtures.assign("shf-mon", "emp-03"),
                        TestFixtures.assign("shf-wed", "emp-03")));

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.rule()).isEqualTo("WEEKLY_HOURS_EXCEEDED");
        assertThat(v.affectedEmployeeId()).isEqualTo("emp-03");
        assertThat(v.affectedShiftIds()).containsExactlyInAnyOrder("shf-mon", "shf-wed");
    }

    @Test
    @DisplayName("two 8h shifts in the same week are within a 40h cap")
    void underCapacityOK() {
        Employee alice = TestFixtures.employee("emp-01", "Alice",
                40, Set.of(), TestFixtures.weekdayWindows(java.time.LocalTime.MIN, java.time.LocalTime.MAX));
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift wed = TestFixtures.shift("shf-wed", TestFixtures.at(2, 6, 0), TestFixtures.at(2, 14, 0));

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(mon, wed),
                List.of(TestFixtures.assign("shf-mon", "emp-01"),
                        TestFixtures.assign("shf-wed", "emp-01")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("rolling window: 8h shifts on Sun + Mon + ... + Sat = 56h breaches 40h cap")
    void rollingWindowCatchesSpread() {
        Employee alice = TestFixtures.employee("emp-01", "Alice",
                40, Set.of(), TestFixtures.weekdayWindows(java.time.LocalTime.MIN, java.time.LocalTime.MAX));
        List<Shift> shifts = new ArrayList<>();
        List<com.flightcentre.scheduling.domain.Assignment> assignments = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            Shift s = TestFixtures.shift("shf-" + i,
                    TestFixtures.at(i, 6, 0), TestFixtures.at(i, 14, 0));
            shifts.add(s);
            assignments.add(TestFixtures.assign(s.id(), "emp-01"));
        }
        var ctx = TestFixtures.context(List.of(alice), shifts, assignments);

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).affectedShiftIds()).hasSize(7);
    }

    @Test
    @DisplayName("shifts 8 days apart do NOT both count in the same rolling 168h window")
    void shiftsOutsideWindowIgnored() {
        Employee carol = TestFixtures.employee("emp-03", "Carol",
                20, Set.of(), TestFixtures.weekdayWindows(java.time.LocalTime.MIN, java.time.LocalTime.MAX));
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(6, 0), TestFixtures.monAt(18, 0));
        Shift nextTue = TestFixtures.shift("shf-tue",
                TestFixtures.at(8, 6, 0), TestFixtures.at(8, 18, 0));

        var ctx = TestFixtures.context(
                List.of(carol),
                List.of(mon, nextTue),
                List.of(TestFixtures.assign("shf-mon", "emp-03"),
                        TestFixtures.assign("shf-tue", "emp-03")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }
}

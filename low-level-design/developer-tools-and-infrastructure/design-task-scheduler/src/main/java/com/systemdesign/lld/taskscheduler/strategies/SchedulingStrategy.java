package com.systemdesign.lld.taskscheduler;

import java.time.LocalDateTime;
import java.util.Optional;

interface SchedulingStrategy {

    Optional<LocalDateTime> getNextExecutionTime(LocalDateTime lastExecutionTime);
}

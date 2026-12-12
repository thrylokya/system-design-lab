package org.personalprojects.jobscheduler.engine;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.personalprojects.jobscheduler.entity.RunDetails;
import org.personalprojects.jobscheduler.enums.StatusEnum;
import org.personalprojects.jobscheduler.queue.JobQueue;
import org.personalprojects.jobscheduler.repository.RunRepository;
import org.springframework.data.domain.Limit;

@ExtendWith(MockitoExtension.class)
class ExecutionEngineDispatchTests {

    @Mock
    private RunRepository runRepository;

    @Test
    void skipsPollingWhenQueueIsFullAndDispatchesWhenCapacityReturns() {
        ExecutionEngine engine = new ExecutionEngine(runRepository);
        try (MockedStatic<JobQueue> queue = mockStatic(JobQueue.class)) {
            queue.when(JobQueue::getRemainingCapacity).thenReturn(0);

            engine.execute();

            verifyNoInteractions(runRepository);
            queue.verify(() -> JobQueue.enqueue(anyInt()), never());

            queue.when(JobQueue::getRemainingCapacity).thenReturn(1);
            RunDetails run = mock(RunDetails.class);
            when(run.getRunId()).thenReturn(42);
            when(runRepository.getByStatus(StatusEnum.CREATED.name(), Limit.of(1))).thenReturn(List.of(run));

            engine.execute();

            verify(runRepository).getByStatus(StatusEnum.CREATED.name(), Limit.of(1));
            verify(run).setStatus(StatusEnum.RUNNING.name());
            verify(runRepository).saveAndFlush(run);
            queue.verify(() -> JobQueue.enqueue(42));
        } finally {
            engine.stopWorker();
        }
    }
}

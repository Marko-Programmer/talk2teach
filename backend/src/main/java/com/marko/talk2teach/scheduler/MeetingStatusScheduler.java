package com.marko.talk2teach.scheduler;

import com.marko.talk2teach.model.MeetingStatus;
import com.marko.talk2teach.repository.MeetingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class MeetingStatusScheduler {

    private final MeetingRepository meetingRepository;
    private final Clock clock;

    @Scheduled(fixedRate = 900000)
    @Transactional
    public void autoUpdateMeetingStatus() {
        LocalDateTime now = LocalDateTime.now(clock);

        meetingRepository.updateStatusForExpiredMeetings(MeetingStatus.COMPLETED, MeetingStatus.PLANNED, now);
    }

}

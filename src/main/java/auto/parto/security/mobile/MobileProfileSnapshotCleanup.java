package auto.parto.security.mobile;

import auto.parto.persistence.MobileProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import reactor.core.publisher.Mono;

import java.time.Clock;

/** Removes expired private mobile profile replay snapshots in bounded batches. */
public final class MobileProfileSnapshotCleanup {
    private static final Logger log = LoggerFactory.getLogger(MobileProfileSnapshotCleanup.class);
    private static final int BATCH_SIZE = 500;
    private static final int MAX_BATCHES_PER_RUN = 10;

    private final MobileProfileRepository profiles;
    private final Clock clock;

    public MobileProfileSnapshotCleanup(MobileProfileRepository profiles, Clock clock) {
        this.profiles = profiles;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${auth.mobile.profile-snapshot-cleanup-delay-ms:60000}")
    public void cleanExpiredSnapshots() {
        cleanBatch(0).doOnError(error -> log.warn("Mobile profile replay snapshot cleanup failed"))
                .onErrorResume(error -> Mono.empty()).subscribe();
    }

    private Mono<Void> cleanBatch(int batch) {
        return Mono.defer(() -> profiles.purgeExpiredSnapshots(clock.instant(), BATCH_SIZE))
                .flatMap(deleted -> deleted == BATCH_SIZE && batch + 1 < MAX_BATCHES_PER_RUN
                        ? cleanBatch(batch + 1) : Mono.<Void>empty());
    }
}

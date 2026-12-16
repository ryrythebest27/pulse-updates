package ultrafps.pulse.phone.audio;

import java.util.concurrent.BlockingQueue;

interface PcMusicSource {
    BlockingQueue<short[]> queue();
    boolean owns(Thread thread);
    boolean listening();
    long packetAt();
    double volume();
    void played(short[] pcm,double level);
    void underrun();
    void finished(Thread owner);
}

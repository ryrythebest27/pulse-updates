package ultrafps.pulse.security;

import jdk.jfr.Recording;

/** Keep optional FPS profiling useful without recording environment or launch credentials. */
public final class RecordingPrivacy {
    private RecordingPrivacy() {}
    public static void apply(Recording recording) {
        recording.disable("jdk.JVMInformation");
        recording.disable("jdk.InitialEnvironmentVariable");
        recording.disable("jdk.InitialSystemProperty");
        recording.disable("jdk.SystemProcess");
    }
}

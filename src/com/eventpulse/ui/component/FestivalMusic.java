package com.eventpulse.ui.component;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;

/**
 * Original looping college-festival soundtrack synthesised in real time with
 * the JDK's built-in MIDI synthesizer (Gervill). No audio files or third-party
 * libraries are bundled: the sequence is composed in code as an uplifting
 * 126 BPM anthem in A minor (Am - F - C - G) with saw lead, square arpeggio,
 * warm pad, synth bass and a four-on-the-floor drum groove.
 *
 * <p>Audio is strictly optional. If no output device or synthesizer is
 * available, {@link #start()} simply returns false and the intro stays silent
 * instead of failing.</p>
 */
public final class FestivalMusic {

    public static final int BPM = 126;
    private static final int PPQ = 480;
    private static final int BEAT_TICKS = PPQ;
    private static final int BAR_TICKS = BEAT_TICKS * 4;
    private static final int BARS = 8;
    public static final int TOTAL_TICKS = BAR_TICKS * BARS;

    private static final int CHANNEL_LEAD = 0;
    private static final int CHANNEL_PAD = 1;
    private static final int CHANNEL_BASS = 2;
    private static final int CHANNEL_ARP = 3;
    private static final int CHANNEL_DRUMS = 9;

    private static final int[] BASS_ROOTS = {33, 29, 36, 31}; // A1, F1, C2, G1
    private static final int[][] CHORDS = {
            {57, 60, 64}, // A minor: A3 C4 E4
            {53, 57, 60}, // F major: F3 A3 C4
            {55, 60, 64}, // C major (second inversion): G3 C4 E4
            {55, 59, 62}  // G major: G3 B3 D4
    };
    private static final int[][] ARP_NOTES = {
            {69, 72, 76, 81}, // A4 C5 E5 A5
            {65, 69, 72, 77}, // F4 A4 C5 F5
            {67, 72, 76, 79}, // G4 C5 E5 G5
            {67, 71, 74, 79}  // G4 B4 D5 G5
    };
    private static final int[] ARP_PATTERN = {
            0, 1, 2, 3, 2, 1, 0, 1,
            2, 3, 2, 1, 0, 1, 2, 3
    };
    private static final int[][] LEAD_PATTERNS = {
            {76, 76, 74, 76, 81, 79, 76, 74}, // E5 E5 D5 E5 A5 G5 E5 D5
            {72, 72, 74, 72, 77, 76, 72, 69}, // C5 C5 D5 C5 F5 E5 C5 A4
            {76, 76, 74, 76, 79, 76, 72, 74}, // E5 E5 D5 E5 G5 E5 C5 D5
            {74, 74, 76, 74, 71, 74, 79, 77}  // D5 D5 E5 D5 B4 D5 G5 F5
    };

    private Sequencer sequencer;
    private boolean playing;

    /**
     * Builds the complete 8-bar looping sequence. Pure data construction: it
     * never touches an audio device, which also makes it safe to unit-test in
     * headless environments.
     */
    public static Sequence compose() {
        try {
            Sequence sequence = new Sequence(Sequence.PPQ, PPQ);
            Track conductor = sequence.createTrack();
            addTempo(conductor, 0, 60_000_000f / BPM);
            addTimeSignature(conductor, 0, 4, 2);
            addEndOfTrack(conductor, TOTAL_TICKS);

            Track lead = sequence.createTrack();
            Track pad = sequence.createTrack();
            Track bass = sequence.createTrack();
            Track arp = sequence.createTrack();
            Track drums = sequence.createTrack();

            setupChannel(lead, CHANNEL_LEAD, 81, 96, 64, 45, 18);   // saw lead
            setupChannel(pad, CHANNEL_PAD, 89, 70, 64, 78, 42);     // warm pad
            setupChannel(bass, CHANNEL_BASS, 38, 110, 64, 6, 0);    // synth bass
            setupChannel(arp, CHANNEL_ARP, 80, 76, 82, 34, 24);     // square arp, right
            setupChannel(drums, CHANNEL_DRUMS, -1, 104, 64, 18, 0); // standard kit

            for (int bar = 0; bar < BARS; bar++) {
                int start = bar * BAR_TICKS;
                int chord = bar % 4;

                // Pad: one sustained chord per bar.
                for (int note : CHORDS[chord]) {
                    addNote(pad, CHANNEL_PAD, note, start, BAR_TICKS - 40, 54);
                }

                // Lead: anthemic eighth-note hook.
                int[] hook = LEAD_PATTERNS[chord];
                for (int step = 0; step < hook.length; step++) {
                    addNote(lead, CHANNEL_LEAD, hook[step],
                            start + step * (BEAT_TICKS / 2), BEAT_TICKS / 2 - 45,
                            step % 4 == 0 ? 92 : 84);
                }

                // Bass: pumping quarter notes with octave off-beat stabs.
                int root = BASS_ROOTS[chord];
                for (int beat = 0; beat < 4; beat++) {
                    int tick = start + beat * BEAT_TICKS;
                    addNote(bass, CHANNEL_BASS, root, tick, BEAT_TICKS - 70, 108);
                    addNote(bass, CHANNEL_BASS, root + 12, tick + BEAT_TICKS / 2, 150, 74);
                }

                // Arp: sparkling sixteenth-note pattern.
                for (int step = 0; step < 16; step++) {
                    int note = ARP_NOTES[chord][ARP_PATTERN[step]];
                    addNote(arp, CHANNEL_ARP, note,
                            start + step * (BEAT_TICKS / 4), 110,
                            step % 4 == 0 ? 76 : 64);
                }

                // Drums: four-on-the-floor kick, claps on 2 & 4, hats, crashes.
                for (int beat = 0; beat < 4; beat++) {
                    int tick = start + beat * BEAT_TICKS;
                    addDrum(drums, 36, tick, 110, 118); // kick
                    if (beat == 1 || beat == 3) {
                        addDrum(drums, 39, tick, 110, 106); // hand clap
                    }
                    addDrum(drums, 42, tick, 70, 64);       // closed hat on beat
                    addDrum(drums, 46, tick + BEAT_TICKS / 2, 120, 82); // open hat off-beat
                    addDrum(drums, 42, tick + BEAT_TICKS / 2, 60, 54);
                }
                // Light sixteenth-note shaker motion.
                for (int step = 1; step < 16; step += 2) {
                    if (step % 4 != 2) {
                        addDrum(drums, 42, start + step * (BEAT_TICKS / 4), 45, 44);
                    }
                }
                if (bar == 0 || bar == 4) {
                    addDrum(drums, 49, start, 160, 100); // crash
                }
            }

            addEndOfTrack(lead, TOTAL_TICKS);
            addEndOfTrack(pad, TOTAL_TICKS);
            addEndOfTrack(bass, TOTAL_TICKS);
            addEndOfTrack(arp, TOTAL_TICKS);
            addEndOfTrack(drums, TOTAL_TICKS);
            return sequence;
        } catch (InvalidMidiDataException ex) {
            throw new IllegalStateException("Could not compose the festival soundtrack.", ex);
        }
    }

    private static void setupChannel(Track track, int channel, int program, int volume,
                                     int pan, int reverb, int chorus) throws InvalidMidiDataException {
        if (program >= 0) {
            track.add(new MidiEvent(new ShortMessage(ShortMessage.PROGRAM_CHANGE, channel, program, 0), 0));
        }
        track.add(new MidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, channel, 7, clamp(volume)), 0));
        track.add(new MidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, channel, 10, clamp(pan)), 0));
        track.add(new MidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, channel, 91, clamp(reverb)), 0));
        if (chorus > 0) {
            track.add(new MidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, channel, 93, clamp(chorus)), 0));
        }
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(127, value));
    }

    private static void addNote(Track track, int channel, int note, int startTick, int durationTicks,
                                int velocity) throws InvalidMidiDataException {
        int safeDuration = Math.max(1, durationTicks);
        track.add(new MidiEvent(new ShortMessage(ShortMessage.NOTE_ON, channel, note, clamp(velocity)),
                startTick));
        track.add(new MidiEvent(new ShortMessage(ShortMessage.NOTE_OFF, channel, note, 0),
                startTick + safeDuration));
    }

    private static void addDrum(Track track, int note, int startTick, int durationTicks, int velocity)
            throws InvalidMidiDataException {
        addNote(track, CHANNEL_DRUMS, note, startTick, durationTicks, velocity);
    }

    private static void addTempo(Track track, long tick, float microsPerQuarter)
            throws InvalidMidiDataException {
        int value = Math.round(microsPerQuarter);
        byte[] data = {
                (byte) ((value >> 16) & 0xFF),
                (byte) ((value >> 8) & 0xFF),
                (byte) (value & 0xFF)
        };
        track.add(new MidiEvent(new MetaMessage(0x51, data, data.length), tick));
    }

    private static void addTimeSignature(Track track, long tick, int numerator, int denominatorPower)
            throws InvalidMidiDataException {
        byte[] data = {(byte) numerator, (byte) denominatorPower, 24, 8};
        track.add(new MidiEvent(new MetaMessage(0x58, data, data.length), tick));
    }

    private static void addEndOfTrack(Track track, long tick) throws InvalidMidiDataException {
        track.add(new MidiEvent(new MetaMessage(0x2F, new byte[0], 0), tick));
    }

    /**
     * Starts looping the soundtrack. Returns true when audio is playing; any
     * missing device or synthesizer failure returns false silently.
     */
    public boolean start() {
        if (playing) {
            return true;
        }
        try {
            Sequence sequence = compose();
            Sequencer candidate = MidiSystem.getSequencer();
            if (candidate == null) {
                return false;
            }
            candidate.open();
            candidate.setSequence(sequence);
            candidate.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
            candidate.start();
            sequencer = candidate;
            playing = true;
            return true;
        } catch (Throwable failure) {
            stop();
            return false;
        }
    }

    public void stop() {
        Sequencer current = sequencer;
        sequencer = null;
        playing = false;
        if (current != null) {
            try {
                current.stop();
            } catch (Throwable ignored) {
                // The sequencer may already be closed.
            }
            try {
                current.close();
            } catch (Throwable ignored) {
                // Best effort cleanup.
            }
        }
    }

    public boolean isPlaying() {
        return playing;
    }

    /** Convenience for tests and diagnostics: number of generated tracks. */
    public static int trackCount() {
        return compose().getTracks().length;
    }

    /** Convenience for tests: total note-on events generated across all tracks. */
    public static int noteOnCount() {
        int count = 0;
        for (Track track : compose().getTracks()) {
            for (int i = 0; i < track.size(); i++) {
                MidiEvent event = track.get(i);
                MidiMessage message = event.getMessage();
                if (message instanceof ShortMessage shortMessage
                        && shortMessage.getCommand() == ShortMessage.NOTE_ON
                        && shortMessage.getData2() > 0) {
                    count++;
                }
            }
        }
        return count;
    }
}

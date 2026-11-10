import math
import struct
import wave
import random
import os
import shutil

SAMPLE_RATE = 44100

def clamp(val, low=-1.0, high=1.0):
    return max(low, min(high, val))

def normalize(samples, target_peak=0.98):
    max_peak = max((abs(s) for s in samples), default=0.0)
    if max_peak > 0:
        factor = target_peak / max_peak
        return [s * factor for s in samples]
    return samples

def write_wav(filepath, left_channel, right_channel=None):
    os.makedirs(os.path.dirname(filepath), exist_ok=True)
    is_stereo = right_channel is not None
    n_channels = 2 if is_stereo else 1
    n_frames = len(left_channel)
    
    with wave.open(filepath, 'w') as wf:
        wf.setnchannels(n_channels)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        
        packed = bytearray()
        for i in range(n_frames):
            l = clamp(left_channel[i])
            val_l = int(l * 32767)
            packed.extend(struct.pack('<h', val_l))
            if is_stereo:
                r = clamp(right_channel[i])
                val_r = int(r * 32767)
                packed.extend(struct.pack('<h', val_r))
        wf.writeframes(packed)
    print(f"Generated: {filepath} ({n_frames/SAMPLE_RATE:.2f}s, channels={n_channels})")

# -------------------------------------------------------------
# 1. MOVE SOUND (WASD keypress - punchy, crisp, clearly audible retro blip)
# -------------------------------------------------------------
def generate_move_sfx():
    duration = 0.085 # 85ms
    n_samples = int(SAMPLE_RATE * duration)
    samples = []
    
    for i in range(n_samples):
        t = i / SAMPLE_RATE
        progress = t / duration
        
        # Crisp upward pitch sweep: starts at 520 Hz and slides up to 960 Hz
        freq = 520.0 + (960.0 - 520.0) * (progress ** 0.7)
        phase = 2.0 * math.pi * freq * t
        
        # Rich tone: Fundamental + 2nd harmonic + slight 3rd (arcade blip)
        tone = (math.sin(phase) + 
                0.40 * math.sin(2.0 * phase) + 
                0.20 * math.sin(3.0 * phase))
        
        # Snappy tactile transient click at the very start (0-6ms) for instant punch
        click = 0.0
        if t < 0.008:
            click = math.sin(2.0 * math.pi * 1800.0 * t) * (1.0 - t / 0.008) * 0.7
            
        # Envelope: very snappy attack (2ms), full punch, then clean exponential decay
        if t < 0.003:
            env = t / 0.003
        else:
            env = math.exp(-progress * 5.0)
            
        val = math.tanh((tone * env + click) * 1.5)
        samples.append(val)
        
    return normalize(samples, target_peak=0.98)

# -------------------------------------------------------------
# 2. HIT STONE SOUND (Snake smashing into solid stone / rock)
# -------------------------------------------------------------
def generate_hit_stone_sfx():
    duration = 0.45 # 450ms
    n_samples = int(SAMPLE_RATE * duration)
    samples = []
    random.seed(1337)
    
    for i in range(n_samples):
        t = i / SAMPLE_RATE
        progress = t / duration
        
        # Layer 1: Heavy punchy sub-bass drop (340 Hz dropping to 65 Hz)
        punch_freq = 65.0 + 275.0 * math.exp(-progress * 18.0)
        punch_env = math.exp(-progress * 7.5) if t > 0.002 else (t / 0.002)
        punch = math.sin(2.0 * math.pi * punch_freq * t) * punch_env * 1.0
        
        # Layer 2: Stone shattering crackle (loud crunchy filtered noise in 1-4 kHz)
        noise = (random.random() * 2.0 - 1.0)
        crackle_env = math.exp(-progress * 11.0) if t > 0.004 else (t / 0.004)
        # Modulate noise with resonance
        crackle = noise * crackle_env * 0.95
        
        # Layer 3: High-frequency initial rock-impact snap (hard impact click)
        impact_snap = 0.0
        if t < 0.025:
            impact_snap = math.sin(2.0 * math.pi * 2200.0 * t) * (1.0 - t / 0.025) * 1.2
            
        # Layer 4: Solid rock body resonance (140 Hz & 280 Hz)
        body = (math.sin(2.0 * math.pi * 140.0 * t) * 0.6 + 
                math.sin(2.0 * math.pi * 280.0 * t) * 0.4) * math.exp(-progress * 6.0)
        
        # Soft saturation / compression to make it loud, thick, and booming
        val = math.tanh((punch + crackle + impact_snap + body) * 1.6)
        samples.append(val)
        
    return normalize(samples, target_peak=0.99)

# -------------------------------------------------------------
# 3. HIT SELF SOUND (Snake biting / colliding with its own body)
# -------------------------------------------------------------
def generate_hit_self_sfx():
    duration = 0.38 # 380ms
    n_samples = int(SAMPLE_RATE * duration)
    samples = []
    
    for i in range(n_samples):
        t = i / SAMPLE_RATE
        progress = t / duration
        
        # Layer 1: Sharp "Chomp / Bite" snap (fast pitch dive 1400 Hz -> 350 Hz)
        snap_freq = 350.0 + 1050.0 * math.exp(-progress * 25.0)
        snap_env = math.exp(-progress * 12.0) if t > 0.003 else (t / 0.003)
        bite_snap = math.sin(2.0 * math.pi * snap_freq * t) * snap_env * 1.1
        
        # Layer 2: Comical rubbery squish / boing (FM modulation wobble)
        # Carrier 320 Hz, Modulator 45 Hz with high mod index
        mod_idx = 4.5 * math.exp(-progress * 9.0)
        wobble_freq = 160.0 + 260.0 * math.exp(-progress * 10.0)
        squelch = math.sin(2.0 * math.pi * wobble_freq * t + 
                          mod_idx * math.sin(2.0 * math.pi * 50.0 * t))
        squelch_env = math.exp(-progress * 7.0) if t > 0.004 else (t / 0.004)
        
        # Layer 3: Low body thud (150 Hz -> 80 Hz)
        thud = math.sin(2.0 * math.pi * 120.0 * t) * math.exp(-progress * 8.0) * 0.7
        
        # Saturation
        val = math.tanh((bite_snap * 0.9 + squelch * 0.85 + thud * 0.6) * 1.5)
        samples.append(val)
        
    return normalize(samples, target_peak=0.99)

# -------------------------------------------------------------
# 4. BACKGROUND MUSIC (Arcade Snake Groove)
# -------------------------------------------------------------
def note_to_freq(note_str):
    notes = {'C': -9, 'C#': -8, 'D': -7, 'D#': -6, 'E': -5, 'F': -4,
             'F#': -3, 'G': -2, 'G#': -1, 'A': 0, 'A#': 1, 'B': 2}
    name = note_str[:-1]
    octave = int(note_str[-1])
    semitones = notes[name] + (octave - 4) * 12
    return 440.0 * (2.0 ** (semitones / 12.0))

def generate_bgm():
    bpm = 130.0
    beat_sec = 60.0 / bpm
    sixteenth_sec = beat_sec / 4.0
    total_bars = 8
    total_beats = total_bars * 4
    total_duration = total_beats * beat_sec
    n_samples = int(SAMPLE_RATE * total_duration)
    
    left = [0.0] * n_samples
    right = [0.0] * n_samples
    
    # Drums
    for beat in range(total_beats):
        beat_start = int(beat * beat_sec * SAMPLE_RATE)
        beat_idx = beat % 4
        
        # Kick
        if beat_idx == 0 or beat_idx == 2:
            kick_len = int(0.18 * SAMPLE_RATE)
            for j in range(kick_len):
                if beat_start + j < n_samples:
                    tj = j / SAMPLE_RATE
                    k_freq = 45.0 + 130.0 * math.exp(-tj * 35.0)
                    k_env = math.exp(-tj * 18.0)
                    k_val = math.sin(2.0 * math.pi * k_freq * tj) * k_env * 0.7
                    left[beat_start + j] += k_val
                    right[beat_start + j] += k_val
                    
        # Snare
        if beat_idx == 1 or beat_idx == 3:
            snare_len = int(0.20 * SAMPLE_RATE)
            random.seed(beat * 997)
            for j in range(snare_len):
                if beat_start + j < n_samples:
                    tj = j / SAMPLE_RATE
                    noise = (random.random() * 2.0 - 1.0)
                    s_env = math.exp(-tj * 22.0)
                    tone = math.sin(2.0 * math.pi * 210.0 * tj) * math.exp(-tj * 30.0) * 0.4
                    s_val = (noise * 0.6 + tone) * s_env * 0.45
                    left[beat_start + j] += s_val
                    right[beat_start + j] += s_val
                    
        # Hi-hat
        for sub in range(4):
            hh_start = beat_start + int(sub * sixteenth_sec * SAMPLE_RATE)
            hh_len = int(0.04 * SAMPLE_RATE)
            random.seed((beat * 4 + sub) * 123)
            gain = 0.22 if sub % 2 == 1 else 0.12
            for j in range(hh_len):
                if hh_start + j < n_samples:
                    tj = j / SAMPLE_RATE
                    noise = (random.random() * 2.0 - 1.0)
                    hh_env = math.exp(-tj * 95.0)
                    hh_val = noise * hh_env * gain
                    left[hh_start + j] += hh_val * 0.7
                    right[hh_start + j] += hh_val * 1.1

    # Bassline
    bass_roots = ['A1', 'A1', 'F1', 'F1', 'C2', 'C2', 'G1', 'G1']
    for bar in range(total_bars):
        root = bass_roots[bar]
        root_f = note_to_freq(root)
        oct_f = root_f * 2.0
        fifth_f = root_f * 1.5
        
        bar_start = int(bar * 4 * beat_sec * SAMPLE_RATE)
        pattern = [root_f, root_f, oct_f, root_f, fifth_f, oct_f, root_f, oct_f] * 2
        
        for step in range(16):
            freq = pattern[step]
            step_start = bar_start + int(step * sixteenth_sec * SAMPLE_RATE)
            note_len = int(sixteenth_sec * 0.88 * SAMPLE_RATE)
            
            for j in range(note_len):
                if step_start + j < n_samples:
                    tj = j / SAMPLE_RATE
                    phase = 2.0 * math.pi * freq * tj
                    sq = 0.5 * (1.0 if (phase % (2.0 * math.pi)) < math.pi else -1.0)
                    tri = 0.5 * (2.0 * abs(2.0 * (tj * freq - math.floor(tj * freq + 0.5))) - 1.0)
                    wave_val = (sq * 0.4 + tri * 0.6)
                    env = math.exp(-tj * 14.0)
                    b_val = wave_val * env * 0.38
                    left[step_start + j] += b_val
                    right[step_start + j] += b_val

    # Chords
    chords = [
        ['A3', 'C4', 'E4', 'A4'],
        ['A3', 'C4', 'E4', 'A4'],
        ['F3', 'A3', 'C4', 'F4'],
        ['F3', 'A3', 'C4', 'F4'],
        ['C3', 'E3', 'G3', 'C4'],
        ['C3', 'E3', 'G3', 'C4'],
        ['G3', 'B3', 'D4', 'G4'],
        ['G3', 'B3', 'D4', 'G4'],
    ]
    for bar in range(total_bars):
        bar_chord = chords[bar]
        bar_start = int(bar * 4 * beat_sec * SAMPLE_RATE)
        for step in range(16):
            note = bar_chord[step % len(bar_chord)]
            freq = note_to_freq(note)
            step_start = bar_start + int(step * sixteenth_sec * SAMPLE_RATE)
            note_len = int(sixteenth_sec * 0.7 * SAMPLE_RATE)
            pan = math.sin(step * 0.8) * 0.4
            gain_l = 0.5 - pan
            gain_r = 0.5 + pan
            for j in range(note_len):
                if step_start + j < n_samples:
                    tj = j / SAMPLE_RATE
                    phase = 2.0 * math.pi * freq * tj
                    pulse = 0.3 if (phase % (2.0 * math.pi)) < (0.5 * math.pi) else -0.3
                    env = math.exp(-tj * 20.0)
                    arp_val = pulse * env * 0.22
                    left[step_start + j] += arp_val * gain_l
                    right[step_start + j] += arp_val * gain_r

    # Melody
    melody_notes = [
        ('E5', 0.0, 0.5), ('A5', 0.5, 0.5), ('B5', 1.0, 0.5), ('C6', 1.5, 1.0),
        ('B5', 2.5, 0.5), ('A5', 3.0, 1.0),
        ('E5', 4.0, 0.5), ('A5', 4.5, 0.5), ('B5', 5.0, 0.5), ('C6', 5.5, 0.75),
        ('D6', 6.25, 0.75), ('E6', 7.0, 1.0),
        ('F6', 8.0, 0.75), ('E6', 8.75, 0.75), ('D6', 9.5, 0.5),
        ('C6', 10.0, 0.75), ('B5', 10.75, 0.75), ('A5', 11.5, 0.5),
        ('G5', 12.0, 1.0), ('A5', 13.0, 1.0), ('B5', 14.0, 1.5),
        ('G5', 16.0, 0.5), ('C6', 16.5, 0.5), ('D6', 17.0, 0.5), ('E6', 17.5, 1.0),
        ('D6', 18.5, 0.5), ('C6', 19.0, 1.0),
        ('G5', 20.0, 0.5), ('C6', 20.5, 0.5), ('D6', 21.0, 0.5), ('E6', 21.5, 0.75),
        ('F6', 22.25, 0.75), ('G6', 23.0, 1.0),
        ('E6', 24.0, 0.75), ('D6', 24.75, 0.75), ('C6', 25.5, 0.5),
        ('B5', 26.0, 0.75), ('C6', 26.75, 0.75), ('D6', 27.5, 0.5),
        ('E6', 28.0, 1.0), ('D6', 29.0, 1.0), ('B5', 30.0, 1.0), ('A5', 31.0, 0.9),
    ]
    
    for note, start_b, dur_b in melody_notes:
        freq = note_to_freq(note)
        start_samp = int(start_b * beat_sec * SAMPLE_RATE)
        dur_samp = int(dur_b * beat_sec * SAMPLE_RATE)
        
        for j in range(dur_samp):
            idx = start_samp + j
            if idx < n_samples:
                tj = j / SAMPLE_RATE
                dur_s = dur_b * beat_sec
                vib = math.sin(2.0 * math.pi * 5.5 * tj) * 4.0 if tj > 0.12 else 0.0
                curr_freq = freq + vib
                phase = 2.0 * math.pi * curr_freq * tj
                
                sq = 1.0 if (phase % (2.0 * math.pi)) < math.pi else -1.0
                tri = 2.0 * abs(2.0 * (tj * curr_freq - math.floor(tj * curr_freq + 0.5))) - 1.0
                lead_wave = sq * 0.65 + tri * 0.35
                
                if tj < 0.012:
                    env = tj / 0.012
                elif tj > dur_s - 0.03:
                    env = max(0.0, (dur_s - tj) / 0.03)
                else:
                    env = 1.0
                    
                val = lead_wave * env * 0.28
                left[idx] += val * 0.95
                right[idx] += val * 0.85
                delay_offset = int(0.12 * SAMPLE_RATE)
                if idx + delay_offset < n_samples:
                    right[idx + delay_offset] += val * 0.25
                    left[idx + delay_offset] += val * 0.15

    # Limiter
    for i in range(n_samples):
        left[i] = math.tanh(left[i] * 1.1) * 0.85
        right[i] = math.tanh(right[i] * 1.1) * 0.85
        
    return left, right

if __name__ == '__main__':
    base_dir = r"C:\Serpents-Feast\Frontend"
    
    dirs = [
        os.path.join(base_dir, "assets", "audio"),
        os.path.join(base_dir, "core", "src", "main", "resources", "audio"),
    ]
    
    for d in dirs:
        os.makedirs(d, exist_ok=True)
        
    print("Generating High-Presence SFX...")
    move_samples = generate_move_sfx()
    stone_samples = generate_hit_stone_sfx()
    self_samples = generate_hit_self_sfx()
    
    for d in dirs:
        write_wav(os.path.join(d, "move.wav"), move_samples)
        write_wav(os.path.join(d, "hit_stone.wav"), stone_samples)
        write_wav(os.path.join(d, "hit_self.wav"), self_samples)
        
    print("Generating BGM...")
    bgm_l, bgm_r = generate_bgm()
    for d in dirs:
        write_wav(os.path.join(d, "bgm.wav"), bgm_l, bgm_r)
        
    print("Audio generation complete!")

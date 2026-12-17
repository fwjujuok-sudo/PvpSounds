package dev.pvpsounds;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;

/**
 * User-supplied sound files. Drop .mp3 / .wav / .ogg files into
 * &lt;minecraft folder&gt;/pvpsounds/ and pick them from the menu.
 * Files are decoded to PCM once (cached) and played through Java Sound.
 */
public final class CustomSounds {
	private record Pcm(byte[] data, float sampleRate, int channels) {
	}

	private static final Set<String> EXTENSIONS = Set.of("mp3", "wav", "ogg");
	private static final Map<String, Pcm> CACHE = new ConcurrentHashMap<>();

	private CustomSounds() {
	}

	public static Path dir() {
		return FabricLoader.getInstance().getGameDir().resolve("pvpsounds");
	}

	public static void ensureDir() {
		try {
			Files.createDirectories(dir());
		} catch (IOException e) {
			PvpSoundsClient.LOGGER.error("Could not create sound folder {}", dir(), e);
		}
	}

	/** File names (not paths) of every supported audio file in the folder, sorted. */
	public static List<String> list() {
		ensureDir();
		try (Stream<Path> s = Files.list(dir())) {
			return s.filter(Files::isRegularFile)
					.map(p -> p.getFileName().toString())
					.filter(n -> EXTENSIONS.contains(extension(n)))
					.sorted(String.CASE_INSENSITIVE_ORDER)
					.toList();
		} catch (IOException e) {
			return List.of();
		}
	}

	/** Opens the sound folder in the system file manager. */
	public static void openFolder() {
		ensureDir();
		String path = dir().toAbsolutePath().toString();
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		try {
			if (os.contains("win")) {
				new ProcessBuilder("explorer", path).start();
			} else if (os.contains("mac")) {
				new ProcessBuilder("open", path).start();
			} else {
				new ProcessBuilder("xdg-open", path).start();
			}
		} catch (IOException e) {
			PvpSoundsClient.LOGGER.warn("Could not open folder {}", path, e);
		}
	}

	/** Decode in the background so the first play has no delay. */
	public static void preload(String name) {
		if (name == null || name.isBlank()) {
			return;
		}
		Thread t = new Thread(() -> {
			try {
				load(name);
			} catch (Exception ignored) {
				// reported when actually played
			}
		}, "pvpsounds-preload");
		t.setDaemon(true);
		t.start();
	}

	public static void play(String name, float volume, float pitch) {
		float master = 1.0f;
		try {
			master = MinecraftClient.getInstance().options.getSoundVolume(SoundCategory.MASTER);
		} catch (Throwable ignored) {
			// fall back to full volume
		}
		final float vol = Math.max(0.0f, Math.min(1.0f, volume * master));
		final float pit = Math.max(0.5f, Math.min(2.0f, pitch));
		Thread t = new Thread(() -> {
			try {
				playPcm(load(name), vol, pit);
			} catch (Exception e) {
				PvpSoundsClient.LOGGER.warn("Could not play custom sound '{}': {}", name, e.toString());
			}
		}, "pvpsounds-play");
		t.setDaemon(true);
		t.start();
	}

	// ---------------------------------------------------------------- playback

	private static void playPcm(Pcm pcm, float volume, float pitch) throws Exception {
		if (volume <= 0.0001f) {
			return;
		}
		// Changing the sample rate changes the pitch (and speed), like vanilla pitch.
		float rate = pcm.sampleRate() * pitch;
		AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16,
				pcm.channels(), pcm.channels() * 2, rate, false);
		Clip clip = AudioSystem.getClip();
		clip.open(format, pcm.data(), 0, pcm.data().length);
		if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
			FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
			float db = (float) (20.0 * Math.log10(volume));
			gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
		}
		clip.addLineListener(event -> {
			if (event.getType() == LineEvent.Type.STOP) {
				clip.close();
			}
		});
		clip.start();
	}

	// ---------------------------------------------------------------- decoding

	private static Pcm load(String name) throws Exception {
		Path dir = dir().toAbsolutePath().normalize();
		Path file = dir.resolve(name).normalize();
		if (!file.startsWith(dir) || !Files.isRegularFile(file)) {
			throw new IOException("File not found in pvpsounds folder: " + name);
		}
		String key = file + "|" + Files.getLastModifiedTime(file).toMillis();
		Pcm cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}
		Pcm pcm = switch (extension(name)) {
			case "mp3" -> decodeMp3(file);
			case "ogg" -> decodeOgg(file);
			default -> decodeWav(file);
		};
		CACHE.put(key, pcm);
		return pcm;
	}

	private static Pcm decodeMp3(Path file) throws Exception {
		try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
			Bitstream bitstream = new Bitstream(in);
			Decoder decoder = new Decoder();
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			int sampleRate = 44100;
			int channels = 2;
			Header header;
			while ((header = bitstream.readFrame()) != null) {
				SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);
				sampleRate = samples.getSampleFrequency();
				channels = samples.getChannelCount();
				short[] buffer = samples.getBuffer();
				int length = samples.getBufferLength();
				for (int i = 0; i < length; i++) {
					out.write(buffer[i] & 0xFF);
					out.write((buffer[i] >> 8) & 0xFF);
				}
				bitstream.closeFrame();
			}
			bitstream.close();
			return new Pcm(out.toByteArray(), sampleRate, channels);
		}
	}

	private static Pcm decodeOgg(Path file) throws Exception {
		byte[] bytes = Files.readAllBytes(file);
		ByteBuffer input = MemoryUtil.memAlloc(bytes.length);
		try {
			input.put(bytes).flip();
			try (MemoryStack stack = MemoryStack.stackPush()) {
				IntBuffer channels = stack.mallocInt(1);
				IntBuffer sampleRate = stack.mallocInt(1);
				ShortBuffer decoded = STBVorbis.stb_vorbis_decode_memory(input, channels, sampleRate);
				if (decoded == null) {
					throw new IOException("Could not decode OGG file");
				}
				try {
					byte[] out = new byte[decoded.remaining() * 2];
					ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(decoded);
					return new Pcm(out, sampleRate.get(0), channels.get(0));
				} finally {
					MemoryUtil.memFree(decoded);
				}
			}
		} finally {
			MemoryUtil.memFree(input);
		}
	}

	private static Pcm decodeWav(Path file) throws Exception {
		try (AudioInputStream raw = AudioSystem.getAudioInputStream(file.toFile())) {
			AudioFormat f = raw.getFormat();
			AudioFormat target = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, f.getSampleRate(), 16,
					f.getChannels(), f.getChannels() * 2, f.getSampleRate(), false);
			try (AudioInputStream pcm = AudioSystem.getAudioInputStream(target, raw)) {
				return new Pcm(pcm.readAllBytes(), f.getSampleRate(), f.getChannels());
			}
		}
	}

	private static String extension(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}
}

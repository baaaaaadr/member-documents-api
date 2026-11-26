package com.theswarmers.memberdocs;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import javax.imageio.ImageIO;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.theswarmers.memberdocs.member.Member;
import com.theswarmers.memberdocs.member.MemberRepository;
import com.theswarmers.memberdocs.member.Role;

/**
 * Base class for the API tests: full application, real security filter chain, real PostgreSQL.
 * Every test starts from empty tables.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class ApiTestSupport {

	protected static final String PASSWORD = "correct-horse-battery-staple";

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected MemberRepository memberRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JdbcClient jdbc;

	@BeforeEach
	void emptyTables() {
		this.jdbc.sql("truncate table registrations, memberships, events, receipt_counters, members restart identity")
			.update();
	}

	protected Member member(String email, String fullName) {
		return save(email, fullName, Role.MEMBER);
	}

	protected Member admin(String email) {
		return save(email, "Admin " + email, Role.ADMIN);
	}

	private Member save(String email, String fullName, Role role) {
		return this.memberRepository.save(new Member(email, fullName, this.passwordEncoder.encode(PASSWORD), role));
	}

	/**
	 * @return the value for the Authorization header
	 */
	protected String login(Member member) throws Exception {
		String body = this.mvc
			.perform(post("/api/auth/token").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "%s", "password": "%s"}
						""".formatted(member.getEmail(), PASSWORD)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return "Bearer " + JsonPath.read(body, "$.accessToken");
	}

	protected long createEvent(String adminAuth, String title, int capacity) throws Exception {
		Instant startsAt = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
		String body = this.mvc
			.perform(post("/api/admin/events").header("Authorization", adminAuth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"title": "%s", "startsAt": "%s", "location": "Bruxelles", "capacity": %d}
						""".formatted(title, startsAt, capacity)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return idOf(body);
	}

	protected long recordMembership(String adminAuth, long memberId, int year, int amountCents) throws Exception {
		String body = this.mvc
			.perform(post("/api/admin/memberships").header("Authorization", adminAuth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"memberId": %d, "year": %d, "amountCents": %d}
						""".formatted(memberId, year, amountCents)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return idOf(body);
	}

	protected long register(String memberAuth, long eventId) throws Exception {
		String body = this.mvc
			.perform(post("/api/events/{id}/registrations", eventId).header("Authorization", memberAuth))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return idOf(body);
	}

	protected static long idOf(String json) {
		return ((Number) JsonPath.read(json, "$.id")).longValue();
	}

	protected static String pdfText(byte[] pdf) throws IOException {
		try (PDDocument document = Loader.loadPDF(pdf)) {
			return new PDFTextStripper().getText(document);
		}
	}

	protected static String decodeQr(byte[] png) throws Exception {
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
		BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
		// The ticket is a clean generated image, not a photo: PURE_BARCODE makes decoding deterministic.
		return new QRCodeReader().decode(bitmap, Map.of(DecodeHintType.PURE_BARCODE, Boolean.TRUE)).getText();
	}

}

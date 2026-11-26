package com.theswarmers.memberdocs.document;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import com.theswarmers.memberdocs.config.AppProperties;
import com.theswarmers.memberdocs.event.Registration;
import com.theswarmers.memberdocs.membership.Membership;

/**
 * Renders the two official documents of the association: the membership receipt and the
 * certificate of attendance. Both are generated on demand from the database, never stored.
 */
@Component
public class DocumentRenderer {

	private static final ZoneId ZONE = ZoneId.of("Europe/Brussels");

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)
		.withZone(ZONE);

	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE).withZone(ZONE);

	private final AppProperties.Organisation organisation;

	DocumentRenderer(AppProperties properties) {
		this.organisation = properties.organisation();
	}

	public FileContent receipt(Membership membership) {
		String number = membership.getReceiptNumber();
		byte[] pdf = render("Reçu " + number, (page) -> {
			letterhead(page);
			page.heading("Reçu de cotisation");
			page.field("Numéro de reçu", number);
			page.field("Membre", membership.getMember().getFullName());
			page.field("E-mail", membership.getMember().getEmail());
			page.field("Cotisation", "Année " + membership.getYear());
			page.field("Montant payé", amount(membership.getAmountCents()));
			page.field("Date du paiement", DATE.format(membership.getPaidAt()));
			page.paragraph("Nous accusons réception de la cotisation annuelle ci-dessus. Ce reçu est délivré pour"
					+ " servir et valoir ce que de droit.");
			page.footnote("Document généré le " + DATE.format(Instant.now()) + " par " + this.organisation.name()
					+ ". Il peut être régénéré à tout moment depuis l'espace membre.");
		});
		return new FileContent("recu-" + number + ".pdf", MediaType.APPLICATION_PDF, pdf);
	}

	public FileContent certificate(Registration registration) {
		String number = "A-%d-%06d".formatted(registration.getEvent().getId(), registration.getId());
		Instant startsAt = registration.getEvent().getStartsAt();
		byte[] pdf = render("Attestation " + number, (page) -> {
			letterhead(page);
			page.heading("Attestation de participation");
			page.paragraph("Nous attestons que " + registration.getMember().getFullName() + " a participé à"
					+ " l'événement « " + registration.getEvent().getTitle() + " », le " + DATE.format(startsAt)
					+ " à " + registration.getEvent().getLocation() + ".");
			page.field("Numéro d'attestation", number);
			page.field("Présence enregistrée", DATE.format(registration.getCheckedInAt()) + " à "
					+ TIME.format(registration.getCheckedInAt()));
			page.footnote("La présence est enregistrée à l'entrée par lecture du QR code personnel du participant."
					+ " Document généré le " + DATE.format(Instant.now()) + ".");
		});
		return new FileContent("attestation-" + number + ".pdf", MediaType.APPLICATION_PDF, pdf);
	}

	private void letterhead(PageWriter page) {
		page.title(this.organisation.name());
		page.subtitle(this.organisation.city());
	}

	static String amount(int cents) {
		return "%d,%02d €".formatted(cents / 100, cents % 100);
	}

	private static byte[] render(String title, Consumer<PageWriter> body) {
		try (PDDocument document = new PDDocument()) {
			PDPage page = new PDPage(PDRectangle.A4);
			document.addPage(page);
			try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
				body.accept(new PageWriter(stream, page.getMediaBox()));
			}
			document.getDocumentInformation().setTitle(title);
			document.getDocumentInformation().setProducer("member-documents-api");
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			document.save(out);
			return out.toByteArray();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

}

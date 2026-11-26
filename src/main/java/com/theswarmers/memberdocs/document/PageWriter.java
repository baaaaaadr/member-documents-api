package com.theswarmers.memberdocs.document;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/**
 * Writes one A4 page top to bottom: a tiny layout helper so the document code reads like the
 * document itself.
 *
 * <p>Uses the built-in Helvetica (WinAnsi encoding): characters outside that set are replaced
 * by "?". A production setup would embed a Unicode TrueType font instead.
 */
final class PageWriter {

	private static final float MARGIN = 60;

	private final PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

	private final PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

	private final PDPageContentStream stream;

	private final float textWidth;

	private float y;

	PageWriter(PDPageContentStream stream, PDRectangle page) {
		this.stream = stream;
		this.textWidth = page.getWidth() - 2 * MARGIN;
		this.y = page.getHeight() - MARGIN;
	}

	void title(String text) {
		write(this.bold, 20, MARGIN, text);
		this.y -= 24;
	}

	void subtitle(String text) {
		write(this.regular, 11, MARGIN, text);
		this.y -= 48;
	}

	void heading(String text) {
		write(this.bold, 16, MARGIN, text);
		this.y -= 32;
	}

	void field(String label, String value) {
		write(this.bold, 11, MARGIN, label);
		write(this.regular, 11, MARGIN + 150, value);
		this.y -= 20;
	}

	void paragraph(String text) {
		this.y -= 8;
		for (String line : wrap(text, this.regular, 11)) {
			write(this.regular, 11, MARGIN, line);
			this.y -= 16;
		}
		this.y -= 8;
	}

	void footnote(String text) {
		for (String line : wrap(text, this.regular, 8)) {
			write(this.regular, 8, MARGIN, line);
			this.y -= 11;
		}
	}

	private void write(PDFont font, float size, float x, String text) {
		try {
			this.stream.beginText();
			this.stream.setFont(font, size);
			this.stream.newLineAtOffset(x, this.y);
			this.stream.showText(encodable(font, text));
			this.stream.endText();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private List<String> wrap(String text, PDFont font, float size) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : encodable(font, text).split(" ")) {
			String candidate = line.isEmpty() ? word : line + " " + word;
			if (width(font, size, candidate) > this.textWidth && !line.isEmpty()) {
				lines.add(line.toString());
				line = new StringBuilder(word);
			}
			else {
				line = new StringBuilder(candidate);
			}
		}
		if (!line.isEmpty()) {
			lines.add(line.toString());
		}
		return lines;
	}

	private static float width(PDFont font, float size, String text) {
		try {
			return font.getStringWidth(text) / 1000 * size;
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	static String encodable(PDFont font, String text) {
		StringBuilder result = new StringBuilder(text.length());
		text.codePoints().forEach((codePoint) -> {
			String character = new String(Character.toChars(codePoint));
			try {
				font.encode(character);
				result.append(character);
			}
			catch (IOException | IllegalArgumentException ex) {
				result.append('?');
			}
		});
		return result.toString();
	}

}

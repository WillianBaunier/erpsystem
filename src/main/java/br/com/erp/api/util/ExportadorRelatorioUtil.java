package br.com.erp.api.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Exportador generico de relatorios tabulares para Excel (.xlsx, via Apache
 * POI) e PDF (via Apache PDFBox). Usado pelo RelatorioResource para os
 * diferenciais "Exportar PDF" e "Exportar Excel".
 */
public final class ExportadorRelatorioUtil {

    private static final float MARGEM = 40f;
    private static final float ALTURA_LINHA = 16f;
    private static final float TAMANHO_FONTE = 9f;

    private ExportadorRelatorioUtil() {
    }

    public static byte[] gerarExcel(String titulo, List<String> colunas, List<List<String>> linhas) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(titulo.length() > 31 ? titulo.substring(0, 31) : titulo);

            CellStyle estiloCabecalho = workbook.createCellStyle();
            Font fonteCabecalho = workbook.createFont();
            fonteCabecalho.setBold(true);
            estiloCabecalho.setFont(fonteCabecalho);

            Row linhaCabecalho = sheet.createRow(0);
            for (int i = 0; i < colunas.size(); i++) {
                Cell celula = linhaCabecalho.createCell(i);
                celula.setCellValue(colunas.get(i));
                celula.setCellStyle(estiloCabecalho);
            }

            for (int i = 0; i < linhas.size(); i++) {
                Row linha = sheet.createRow(i + 1);
                List<String> valores = linhas.get(i);
                for (int j = 0; j < valores.size(); j++) {
                    linha.createCell(j).setCellValue(valores.get(j));
                }
            }

            for (int i = 0; i < colunas.size(); i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar planilha Excel do relatorio", e);
        }
    }

    public static byte[] gerarPdf(String titulo, List<String> colunas, List<List<String>> linhas) {
        try (PDDocument documento = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);

            PDPageContentStream conteudo = new PDPageContentStream(documento, pagina);
            float y = pagina.getMediaBox().getHeight() - MARGEM;

            conteudo.beginText();
            conteudo.setFont(PDType1Font.HELVETICA_BOLD, 14);
            conteudo.newLineAtOffset(MARGEM, y);
            conteudo.showText(titulo);
            conteudo.endText();
            y -= ALTURA_LINHA * 2;

            conteudo.beginText();
            conteudo.setFont(PDType1Font.HELVETICA_BOLD, TAMANHO_FONTE);
            conteudo.newLineAtOffset(MARGEM, y);
            conteudo.showText(String.join("   |   ", colunas));
            conteudo.endText();
            y -= ALTURA_LINHA;

            conteudo.setFont(PDType1Font.HELVETICA, TAMANHO_FONTE);

            for (List<String> linha : linhas) {
                if (y < MARGEM) {
                    conteudo.close();
                    pagina = new PDPage(PDRectangle.A4);
                    documento.addPage(pagina);
                    conteudo = new PDPageContentStream(documento, pagina);
                    y = pagina.getMediaBox().getHeight() - MARGEM;
                }
                conteudo.beginText();
                conteudo.newLineAtOffset(MARGEM, y);
                conteudo.showText(String.join("   |   ", linha));
                conteudo.endText();
                y -= ALTURA_LINHA;
            }

            conteudo.close();
            documento.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar PDF do relatorio", e);
        }
    }
}

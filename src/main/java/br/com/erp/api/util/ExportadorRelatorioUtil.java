package br.com.erp.api.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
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
    private static final float TAMANHO_FONTE_TITULO = 14f;
    private static final float TAMANHO_FONTE_RODAPE = 8f;
    /** Linha de base do rodape: dentro da margem inferior, abaixo da ultima linha de conteudo (MARGEM). */
    private static final float Y_RODAPE = 20f;
    private static final String RODAPE = "Made by Willian";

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

            sheet.getFooter().setCenter(RODAPE);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar planilha Excel do relatorio", e);
        }
    }

    public static byte[] gerarPdf(String titulo, List<String> colunas, List<List<String>> linhas) {
        try (PDDocument documento = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            try (EscritorPdf escritor = new EscritorPdf(documento)) {
                escritor.escrever(titulo, PDType1Font.HELVETICA_BOLD, TAMANHO_FONTE_TITULO);
                escritor.pularLinha();
                escritor.escrever(String.join("   |   ", colunas), PDType1Font.HELVETICA_BOLD, TAMANHO_FONTE);
                for (List<String> linha : linhas) {
                    escritor.escrever(String.join("   |   ", linha), PDType1Font.HELVETICA, TAMANHO_FONTE);
                }
            }
            documento.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar PDF do relatorio", e);
        }
    }

    /** Escreve linhas de cima para baixo, quebrando textos longos e abrindo paginas quando necessario. */
    private static final class EscritorPdf implements AutoCloseable {

        private final PDDocument documento;
        private PDPageContentStream conteudo;
        private float y;

        private EscritorPdf(PDDocument documento) throws IOException {
            this.documento = documento;
            novaPagina();
        }

        private void novaPagina() throws IOException {
            close();
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            conteudo = new PDPageContentStream(documento, pagina);
            y = pagina.getMediaBox().getHeight() - MARGEM;

            float larguraRodape = largura(RODAPE, PDType1Font.HELVETICA, TAMANHO_FONTE_RODAPE);
            desenhar(RODAPE, PDType1Font.HELVETICA, TAMANHO_FONTE_RODAPE,
                    (pagina.getMediaBox().getWidth() - larguraRodape) / 2, Y_RODAPE);
        }

        private void pularLinha() {
            y -= ALTURA_LINHA;
        }

        private void escrever(String texto, PDFont fonte, float tamanho) throws IOException {
            for (String linha : quebrar(somenteImprimiveis(texto), fonte, tamanho)) {
                if (y < MARGEM) {
                    novaPagina();
                }
                desenhar(linha, fonte, tamanho, MARGEM, y);
                pularLinha();
            }
        }

        private void desenhar(String texto, PDFont fonte, float tamanho, float x, float posicaoY) throws IOException {
            conteudo.beginText();
            conteudo.setFont(fonte, tamanho);
            conteudo.newLineAtOffset(x, posicaoY);
            conteudo.showText(texto);
            conteudo.endText();
        }

        @Override
        public void close() throws IOException {
            if (conteudo != null) {
                conteudo.close();
                conteudo = null;
            }
        }
    }

    /** As fontes padrao do PDF (WinAnsi) nao codificam quebras de linha, emojis etc.: showText lancaria erro. */
    private static String somenteImprimiveis(String texto) {
        StringBuilder resultado = new StringBuilder();
        texto.codePoints().forEach(codigo -> {
            if (Character.isWhitespace(codigo)) {
                resultado.append(' ');
                return;
            }
            String caractere = new String(Character.toChars(codigo));
            try {
                PDType1Font.HELVETICA.encode(caractere);
                resultado.append(caractere);
            } catch (IOException | IllegalArgumentException e) {
                resultado.append('?');
            }
        });
        return resultado.toString();
    }

    private static List<String> quebrar(String texto, PDFont fonte, float tamanho) throws IOException {
        float larguraUtil = PDRectangle.A4.getWidth() - 2 * MARGEM;
        List<String> linhas = new ArrayList<>();
        String restante = texto;
        while (largura(restante, fonte, tamanho) > larguraUtil) {
            int corte = 1;
            while (largura(restante.substring(0, corte + 1), fonte, tamanho) <= larguraUtil) {
                corte++;
            }
            int espaco = restante.lastIndexOf(' ', corte);
            if (espaco > 0) {
                corte = espaco;
            }
            linhas.add(restante.substring(0, corte));
            restante = restante.substring(corte).stripLeading();
        }
        linhas.add(restante);
        return linhas;
    }

    private static float largura(String texto, PDFont fonte, float tamanho) throws IOException {
        return fonte.getStringWidth(texto) / 1000 * tamanho;
    }
}

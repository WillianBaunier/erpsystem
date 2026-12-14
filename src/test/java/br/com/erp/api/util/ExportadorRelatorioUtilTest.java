package br.com.erp.api.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ExportadorRelatorioUtilTest {

    private static final String RODAPE = "Made by Willian";

    private static final List<String> COLUNAS = List.of("Codigo", "Descricao");

    @Test
    void pdfDeveTerRodapeEmTodasAsPaginas() throws IOException {
        List<List<String>> linhas = IntStream.range(0, 120)
                .mapToObj(i -> List.of("P" + i, "Produto " + i))
                .toList();

        try (PDDocument documento = PDDocument.load(ExportadorRelatorioUtil.gerarPdf("Titulo", COLUNAS, linhas))) {
            assertTrue(documento.getNumberOfPages() > 1);
            for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
                assertTrue(textoDaPagina(documento, pagina).contains(RODAPE), "pagina sem rodape: " + pagina);
            }
        }
    }

    @Test
    void conteudoDoPdfNaoDeveSobreporORodape() throws IOException {
        List<List<String>> linhas = IntStream.range(0, 120)
                .mapToObj(i -> List.of("P" + i, "Produto " + i))
                .toList();

        try (PDDocument documento = PDDocument.load(ExportadorRelatorioUtil.gerarPdf("Titulo", COLUNAS, linhas))) {
            float altura = documento.getPage(0).getMediaBox().getHeight();
            PDFTextStripper verificador = new PDFTextStripper() {
                @Override
                protected void writeString(String texto, List<TextPosition> posicoes) throws IOException {
                    if (!texto.contains("Made")) {
                        // coordenada medida a partir do topo: o conteudo termina antes da margem inferior (40pt)
                        posicoes.forEach(p -> assertTrue(p.getYDirAdj() <= altura - 40, texto));
                    }
                    super.writeString(texto, posicoes);
                }
            };
            verificador.getText(documento);
        }
    }

    @Test
    void pdfDeveQuebrarTextoLongoEAceitarCaracteresNaoSuportados() throws IOException {
        String descricao = "palavra ".repeat(40) + "FIM\n\uD83D\uDE00";

        byte[] pdf = ExportadorRelatorioUtil.gerarPdf("Titulo", COLUNAS, List.of(List.of("P1", descricao)));

        try (PDDocument documento = PDDocument.load(pdf)) {
            String texto = textoDaPagina(documento, 1);
            assertTrue(texto.contains("FIM ?"), texto);
        }
    }

    @Test
    void excelDeveTerRodapeDeImpressao() throws IOException {
        byte[] excel = ExportadorRelatorioUtil.gerarExcel("Titulo", COLUNAS, List.of(List.of("P1", "Produto")));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excel))) {
            assertEquals(RODAPE, workbook.getSheetAt(0).getFooter().getCenter());
        }
    }

    private String textoDaPagina(PDDocument documento, int pagina) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(pagina);
        stripper.setEndPage(pagina);
        return stripper.getText(documento);
    }
}

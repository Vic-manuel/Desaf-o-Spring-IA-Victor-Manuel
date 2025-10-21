package mx.txalcala.springia.services.impl;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class PdfIngestionService {

    private static final Logger log = LoggerFactory.getLogger(PdfIngestionService.class);
    private final VectorStore vectorStore;

    // Inyecta el recurso PDF desde la carpeta 'resources'
    @Value("classpath:/pdf/antecedentes_ficticios.pdf")
    private Resource pdfFile;

    public PdfIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostConstruct // Esta anotación hace que el méto-do se ejecute después de inicializar el componente
    public void ingestPdf() {
        try {
            log.info("Iniciando la ingesta del documento PDF...");

            // 1. Cargar y leer el documento PDF
            PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(pdfFile);
            List<Document> documents = pdfReader.get();
            log.info("PDF leído, {} páginas encontradas.", documents.size());

            // 2. (Opcional) Dividir el texto en fragmentos más pequeños (chunks)
            // Esto mejora la precisión de la búsqueda semántica.
            TokenTextSplitter textSplitter = new TokenTextSplitter();
            List<Document> splitDocuments = textSplitter.apply(documents);
            log.info("Documento dividido en {} fragmentos.", splitDocuments.size());

            // 3. Añadir los documentos a la base de datos vectorial (Chroma)
            vectorStore.add(splitDocuments);
            log.info("Documentos añadidos exitosamente a la base de datos vectorial.");

        } catch (Exception e) {
            log.error("Error durante la ingesta del PDF: ", e);
            throw new RuntimeException("No se pudo procesar el archivo PDF.", e);
        }
    }
}
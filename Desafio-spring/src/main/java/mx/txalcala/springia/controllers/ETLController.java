package mx.txalcala.springia.controllers;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.chroma.vectorstore.ChromaVectorStore;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.reader.ExtractedTextFormatter;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/etls")
@RequiredArgsConstructor
public class ETLController {

    private final ChromaVectorStore vectorStore;

    // Modelo de Chat Conversational de Open IA que usaremos para generar la
    // respuesta final.
    private final OpenAiChatModel openAiChatModel;

    @GetMapping("/pdf")
    public ResponseEntity<String> etlPDF(@RequestParam String message) {
        // Cargar y procesar el PDF
        // PagePDFDocumentReader lee un archivo PDF y lo convierte en documentos de
        // texto
        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(
                "classpath:/pdf/sample2.pdf",
                PdfDocumentReaderConfig.builder()
                        // Comience a leer desde el tope superior del documento
                        .withPageTopMargin(0)
                        // Configurar como se formatea el texto extraido
                        .withPageExtractedTextFormatter(
                                ExtractedTextFormatter.builder()
                                        .withNumberOfBottomTextLinesToDelete(0).build())
                        // Indicar que cada página del PDF sea tratada como un documento separado
                        .withPagesPerDocument(1).build());

        // Crear los embeddings y almacenarlos
        // Convertir el contenido del PDF en vectores y lo añadimos al vectorStore
        vectorStore.add(pdfReader.read());

        // Buscar los documentos más similares semánticamente a la pregunta del usuario
        // Realizar una búsqueda semántica mediante el "message" en el almácen vectorial
        // topK: indica cuantos resultados más relevantes se quieren recuperar.
        List<Document> results = vectorStore
                // Si queremos armar una respuesta inteligente con más de 1 resultado relevante
                .similaritySearch(SearchRequest.builder().query(message).topK(2).build());
        // .similaritySearch(SearchRequest.builder().query(message).topK(1).build());

        // Obtener el texto del resultado más relevante
        // String information = results.getFirst().getText();
        // Preparar una information combinada
        String information = results.stream().map(Document::getText).collect(Collectors.joining("\n"));

        // Crear un prompt para el modelo con la información del PDF
        // Definir una plantilla de prompt que incluya la pregunta del usuario y la
        // info. más relevante
        PromptTemplate promptTemplate = new PromptTemplate(
                "Responde esta pregunta: {message} con la siguiente informacion: {information}");

        // Rellenar las variables message y information con sus valores reales
        Prompt prompt = promptTemplate.create(Map.of(
                "message", message,
                "information", information));

        // El modelo recibe la pregunta + contexto y genera la respuesta
        ChatResponse chatResponse = openAiChatModel.call(prompt);

        // Extraer el texto de la respuesta generada por la IA
        String iaResult = chatResponse.getResult().getOutput().getText();

        // Devolver la respuesta al cliente
        return ResponseEntity.ok(iaResult);

    }

    @PostMapping("/upload")
    public ResponseEntity<String> etlPDFfromFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("message") String message) throws IOException {

        // Guardar el archivo de manera temporal
        Path tempFile = Files.createTempFile("uploaded-", ".pdf");
        Files.write(tempFile, file.getBytes());

        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(
                new FileSystemResource(tempFile.toFile()),
                PdfDocumentReaderConfig.builder()
                        // Comience a leer desde el tope superior del documento
                        .withPageTopMargin(0)
                        // Configurar como se formatea el texto extraido
                        .withPageExtractedTextFormatter(
                                ExtractedTextFormatter.builder()
                                        .withNumberOfBottomTextLinesToDelete(0).build())
                        // Indicar que cada página del PDF sea tratada como un documento separado
                        .withPagesPerDocument(1).build());

        // Crear los embeddings y almacenarlos
        // Convertir el contenido del PDF en vectores y lo añadimos al vectorStore
        vectorStore.add(pdfReader.read());

        // Buscar los documentos más similares semánticamente a la pregunta del usuario
        // Realizar una búsqueda semántica mediante el "message" en el almácen vectorial
        // topK: indica cuantos resultados más relevantes se quieren recuperar.
        List<Document> results = vectorStore
                // Si queremos armar una respuesta inteligente con más de 1 resultado relevante
                // .similaritySearch(SearchRequest.builder().query(message).topK(2).build());
                .similaritySearch(SearchRequest.builder().query(message).topK(1).build());

        if (results.isEmpty()) {
            return ResponseEntity.ok("No se encontró información relevante en el PDF.");
        }

        // Obtener el texto del resultado más relevante
        String information = results.getFirst().getText();
        // Preparar una information combinada
        // String information =
        // results.stream().map(Document::getText).collect(Collectors.joining("\n"));

        // Crear un prompt para el modelo con la información del PDF
        // Definir una plantilla de prompt que incluya la pregunta del usuario y la
        // info. más relevante
        PromptTemplate promptTemplate = new PromptTemplate(
                "Responde esta pregunta: {message} con la siguiente informacion: {information}");

        // Rellenar las variables message y information con sus valores reales
        Prompt prompt = promptTemplate.create(Map.of(
                "message", message,
                "information", information));

        // El modelo recibe la pregunta + contexto y genera la respuesta
        ChatResponse chatResponse = openAiChatModel.call(prompt);

        // Extraer el texto de la respuesta generada por la IA
        String iaResult = chatResponse.getResult().getOutput().getText();

        // Eliminar el archivo temporal
        Files.deleteIfExists(tempFile);

        // Devolver la respuesta al cliente
        return ResponseEntity.ok(iaResult);

    }

    @PostMapping("/upload2")
    public ResponseEntity<String> etlFromFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("message") String message) throws IOException {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("El archivo está vacío");
        }

        File tempFile = null;

        try {
            // Guardar el archivo de manera temporal
            tempFile = File.createTempFile("upload-", ".pdf");
            // Transferir el contenido del Multipartfile al archivo temporal
            file.transferTo(tempFile);

            // Leer el PDF y dividirlo en chunks de texto
            List<String> chunks = extractPdfChunks(tempFile, 1500);

            // Guardar cada chunk en la base de datos vectorial
            for (String chunk : chunks) {
                vectorStore.add(Collections.singletonList(new Document(chunk)));
            }

            // Buscar los documentos más similares semánticamente a la pregunta del usuario
            // Realizar una búsqueda semántica mediante el "message" en el almácen vectorial
            // topK: indica cuantos resultados más relevantes se quieren recuperar.
            List<Document> results = vectorStore
                    // Si queremos armar una respuesta inteligente con más de 1 resultado relevante
                    // .similaritySearch(SearchRequest.builder().query(message).topK(2).build());
                    .similaritySearch(SearchRequest.builder().query(message).topK(1).build());

            if (results.isEmpty()) {
                return ResponseEntity.ok("No se encontró información relevante en el PDF.");
            }

            // Obtener el texto del resultado más relevante
            String information = results.get(0).getText();
            // Preparar una information combinada
            // String information =
            // results.stream().map(Document::getText).collect(Collectors.joining("\n"));

            // Crear un prompt para el modelo con la información del PDF
            // Definir una plantilla de prompt que incluya la pregunta del usuario y la
            // info. más relevante
            PromptTemplate promptTemplate = new PromptTemplate(
                    "Responde esta pregunta: {message} con la siguiente informacion: {information}");

            // Rellenar las variables message y information con sus valores reales
            Prompt prompt = promptTemplate.create(Map.of(
                    "message", message,
                    "information", information));

            // El modelo recibe la pregunta + contexto y genera la respuesta
            ChatResponse chatResponse = openAiChatModel.call(prompt);

            // Extraer el texto de la respuesta generada por la IA
            String iaResult = chatResponse.getResult().getOutput().getText();

            // Devolver la respuesta al cliente
            return ResponseEntity.ok(iaResult);
        } catch (Exception e) {
            // Capturar cualquier error durante el proceso y devolver un 500
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Error al procesar el archivo: " + e.getMessage());
        } finally {
            // Limpiamos el archivo temporal
            if (tempFile != null && tempFile.exists()) {
                tempFile.delete();
            }
        }

    }

    private List<String> extractPdfChunks(File file, int chunkSize) throws IOException {

        // Crear una lista donde almacenamos los chunks del texto extraído
        List<String> chunks = new ArrayList<>();

        // Abrir el PDF usando PDFBox dentro de un try-with-resources
        // Esto asegura que el archivo se cierre automáticamente al terminar
        try (PDDocument document = org.apache.pdfbox.Loader.loadPDF(file)) {

            // Crear un extractor de texto, llamado "stripper"
            PDFTextStripper stripper = new PDFTextStripper();

            // Extraemos todo el texto del documento
            String text = stripper.getText(document);

            // Limpiar y darle mayor forma al texto
            // Reemplazar múltiples espacios, saltos de línea, tabs, etc, por un solo
            // espacio
            // Eliminar espacios al inicio y al final
            text = text.replaceAll("\\s+", " ").trim();

            // Dividir el texto en chunks de tamaño máximo ChunkSize
            for (int start = 0; start < text.length(); start += chunkSize) {
                // Calcular el índice final sin pasarnos del texto
                int end = Math.min(start + chunkSize, text.length());

                // Extraer el substring y agregarlo a la lista de chunks
                chunks.add(text.substring(start, end));
            }
        }

        // Retornamos la lista con los chunks procesados
        return chunks;

    }

}

package mx.txalcala.springia.services.impl;

import mx.txalcala.springia.dtos.SemanticSearchRequestDTO;
import mx.txalcala.springia.models.Attendee;
import mx.txalcala.springia.repos.AttendeeRepo;
//import org.springframework.ai.chat.ChatClient;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SemanticSearchService {

    private final AttendeeRepo attendeeRepo;
    private final VectorStore vectorStore;
    private final ChatClient chatClient; // Usamos la interfaz genérica de Spring AI

    public SemanticSearchService(AttendeeRepo attendeeRepo, VectorStore vectorStore, ChatClient chatClient) {
        this.attendeeRepo = attendeeRepo;
        this.vectorStore = vectorStore;
        this.chatClient = chatClient;
    }

    public Map<String, Object> performSemanticSearch(SemanticSearchRequestDTO request) {
        // 1. Verificar si el asistente está registrado (buscamos por nombre)
        Attendee attendee = attendeeRepo.findByName(request.getName())
                .orElseThrow(() -> new IllegalArgumentException("Asistente con nombre '" + request.getName() + "' no encontrado."));

        // 2. Realizar la búsqueda semántica en la base vectorial
        String combinedQuery = request.getName() + " " + request.getMessage();
        List<Document> similarDocuments = vectorStore.similaritySearch(
                SearchRequest.builder()
                       .query(combinedQuery)
                       .topK(2)
                       .build()
        );

        // 3. Construir el contexto para la IA a partir de los documentos encontrados
        String context = similarDocuments.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));

        // 4. Construir el prompt contextualizado para la IA
        String systemMessage = """
                Eres un asistente de seguridad para un evento.
                Basándote EXCLUSIVAMENTE en los siguientes "Antecedentes Ficticios", determina si el asistente tiene algún registro relevante a su consulta.
                Responde de forma concisa y directa. Si no hay información relevante, indícalo claramente.

                Antecedentes Ficticios:
                ---
                {context}
                ---
                """;

        var systemPrompt = new SystemPromptTemplate(systemMessage).createMessage(Map.of("context", context));
        var userPrompt = new org.springframework.ai.chat.messages.UserMessage(
                "Analiza los antecedentes para el asistente: " + request.getName() + ". Consulta del usuario: '" + request.getMessage() + "'"
        );

        // 5. Llamar al modelo de IA con el prompt
        Prompt prompt = new Prompt(List.of(systemPrompt, userPrompt));
        String aiResponse = chatClient.prompt(prompt).call().content();
        if(aiResponse == null){
            aiResponse = "No se puede generar una respuesta del modelo";
        }

        // 6. Devolver la respuesta JSON estructurada
        assert aiResponse != null;
        return Map.of(
                "attendee", Map.of("name", attendee.getName(), "email", attendee.getEmail()),
                "ai_result", aiResponse
        );
    }
}
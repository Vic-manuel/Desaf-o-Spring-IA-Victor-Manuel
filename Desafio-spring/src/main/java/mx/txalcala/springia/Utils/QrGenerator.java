package mx.txalcala.springia.Utils;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

// Clase utilitaria para generar los códigos QR
// Final para evitar que sea extendida
public final class QrGenerator {

    private QrGenerator() {
    }

    // Generar un QR en PNG codificado en Base 64.
    // Ideal para mostrarlo directamente en etiqutas HTML o en formatos JSON.
    // content: texto o url que contendrá el QR.
    // width: Ancho del QR en pixeles.
    // height: Alto del QR en pixeles.
    public static String generateQrImageBase64(String content, int width, int height) {
        try {
            // Generar primero el PNG como byte[]
            byte[] pngData = generateQrImagePng(content, width, height);

            // Codificar en Base 64 para tener disponible para incrustarlo en cualquier HTML
            return Base64.getEncoder().encodeToString(pngData);
        } catch (Exception e) {
            throw new RuntimeException("Error generando QR Base64", e);
        }
    }

    // Generar un QR Code como PNG (byte[]) para descargarlo como archivo.
    public static byte[] generateQrImagePng(String content, int width, int height) throws Exception {
        // Crear un generador de QR
        QRCodeWriter qrCodeWriter = new QRCodeWriter();

        // Codificamos el contenido en un QR de tamaño width x height
        BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, width, height);

        // Escribir la matriz del QR en un stream como imagen PNG
        ByteArrayOutputStream pngArrayOutputStream = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngArrayOutputStream);

        // Devuelva los bytes del PNG Generado
        return pngArrayOutputStream.toByteArray();

    }

}

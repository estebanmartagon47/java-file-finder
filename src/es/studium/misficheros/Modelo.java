package es.studium.misficheros;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

public final class Modelo {

    public Modelo() {
    }
    public File[] obtenerUnidades() {
        return File.listRoots();
    }

   
    public String normalizarExtension(String texto) {
        String ext = texto.trim().toLowerCase();   // fuera espacios y mayúsculas
        if (ext.startsWith("*")) {                 // quita el * de "*.dll"
            ext = ext.substring(1);
        }
        if (ext.startsWith(".")) {                 // quita el . de ".dll"
            ext = ext.substring(1);
        }
        return ext;
    }

    /**
     * Recorre recursivamente una unidad (todas sus carpetas y subcarpetas)
     * buscando ficheros que terminen en la extensión indicada.
     */
    public int buscarEnUnidad(File unidad, String extension, Consumer<String> alEncontrar) {
        String sufijo = "." + extension;           // buscamos nombres que acaben en ".dll"

        int[] contador = {0};

        try {
            // walkFileTree recorre el árbol de carpetas y, por cada elemento, llama
            // al método correspondiente del "visitante" que le pasamos.
            Files.walkFileTree(unidad.toPath(), new SimpleFileVisitor<Path>() {

                /** Se llama por cada FICHERO encontrado. */
                @Override
                public FileVisitResult visitFile(Path fichero, BasicFileAttributes attrs) {
                    Path nombre = fichero.getFileName();
                    // Comparamos en minúsculas para que "ACLUI.DLL" también cuente
                    if (nombre != null && nombre.toString().toLowerCase().endsWith(sufijo)) {
                        contador[0]++;
                        // toAbsolutePath() da el formato pedido: C:\ruta\nombre.extensión
                        alEncontrar.accept(fichero.toAbsolutePath().toString());
                    }
                    return FileVisitResult.CONTINUE;   // sigue con el siguiente
                }

                /**
                 * Se llama cuando un elemento NO se puede abrir, normalmente por
                 * falta de permisos.
                 * Por defecto lanzaría la excepción y pararía todo: la ignoramos.
                 */
                @Override
                public FileVisitResult visitFileFailed(Path fichero, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }

                /**
                 * Se llama al terminar cada carpeta. Si la lectura de la carpeta
                 * falló a mitad, exc no es null y por defecto se lanzaría,
                 * cortando la búsqueda en TODA la unidad. También la ignoramos.
                 */
                @Override
                public FileVisitResult postVisitDirectory(Path carpeta, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ex) {
            // La unidad entera no está disponible (lector de DVD vacío, unidad
            // de red desconectada...). Simplemente no aporta resultados.
        }
        return contador[0];
    }

    
     // Comprueba si una ruta es de un ejecutable admitido.
 
    public boolean esEjecutable(String ruta) {
        return ruta != null && ruta.trim().toLowerCase().endsWith(".exe");
    }

    /**
     * Lanza el ejecutable como un proceso nuevo del sistema operativo
     * y devuelve su PID (identificador de proceso).
     */
    public long ejecutar(String ruta) throws IOException {
        File exe = new File(ruta.trim());
        if (!exe.isFile()) {
            throw new IOException("El fichero ya no existe o no es accesible.");
        }
        String rutaExe = exe.getAbsolutePath();

        // Guardamos el momento del lanzamiento (con 1 s de margen) para luego
        // reconocer el proceso nuevo y no confundirlo con uno ya abierto antes.
        Instant inicio = Instant.now().minusSeconds(1);

        // Equivale a escribir en la consola:  cmd /c start "" "C:\ruta\programa.exe"
        ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start", "\"\"", "\"" + rutaExe + "\"");
        pb.directory(exe.getParentFile());                 // carpeta de trabajo = la del .exe
                                                          
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD); // no nos interesa lo que escriba cmd
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);
        pb.start();                                        // crea el proceso

        // pb.start().pid() daría el PID de cmd (intermediario), no el del programa,
        // así que buscamos el proceso real entre todos los del sistema.
        return buscarPid(rutaExe, inicio);
    }

    /**
     * Busca entre todos los procesos del sistema el que se acaba de lanzar:
     * aquel cuyo ejecutable es {@code rutaExe} y que arrancó después de {@code inicio}.
     * Lo intenta durante 3 segundos (15 intentos cada 200 ms), porque el
     * programa puede tardar un poco en aparecer.
     *
     * @param rutaExe ruta completa del .exe lanzado
     * @param inicio  momento a partir del cual debe haber arrancado
     * @return su PID, o -1 si no aparece (terminó enseguida o se ejecuta como
     *         administrador y Java no puede leer su información)
     */
    private long buscarPid(String rutaExe, Instant inicio) {
        for (int intento = 0; intento < 15; intento++) {
            // ProcessHandle.allProcesses() = lista de procesos del sistema (como el
            // Administrador de tareas). info() da su ruta, hora de inicio, usuario...
            Optional<ProcessHandle> proceso = ProcessHandle.allProcesses()
                    // 1. Que su ejecutable sea el que hemos lanzado
                    .filter(p -> p.info().command().map(c -> c.equalsIgnoreCase(rutaExe)).orElse(false))
                    // 2. Que haya arrancado después de pulsar (no uno abierto antes)
                    .filter(p -> p.info().startInstant().map(s -> !s.isBefore(inicio)).orElse(false))
                    .findFirst();
            if (proceso.isPresent()) {
                return proceso.get().pid();                // ¡encontrado!
            }
            try {
                Thread.sleep(200);                         // espera y vuelve a mirar
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();        // respeta la interrupción
                break;
            }
        }
        return -1;
    }
}
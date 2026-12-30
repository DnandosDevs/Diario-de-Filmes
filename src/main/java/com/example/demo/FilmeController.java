package com.example.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/filmes")
public class FilmeController {

    @Value("${tmdb.api.key}")
    private String tmdbApiKey;

    private List<Avaliacao> historico = new ArrayList<>();

    public static class Avaliacao {
        public String usuario;
        public String titulo;
        public double nota;
        public String posterUrl;
    }

    public static class ResumoFilme {
        public String titulo;
        public double media;
        public int totalVotos;
        public String posterUrl;

        public ResumoFilme(String titulo, double media, int totalVotos, String posterUrl) {
            this.titulo = titulo;
            this.media = media;
            this.totalVotos = totalVotos;
            this.posterUrl = posterUrl;
        }
    }

    @PostMapping
    public void adicionarAvaliacao(@RequestBody Avaliacao nova) {
        if (nova.posterUrl == null || nova.posterUrl.isEmpty()) {
            nova.posterUrl = buscarCapaNoTmdb(nova.titulo);
        }
        historico.add(nova);
    }

    @GetMapping
    public List<ResumoFilme> listarComMedias() {
        Map<String, List<Double>> notasPorFilme = new LinkedHashMap<>();
        Map<String, String> capasPorFilme = new HashMap<>();

        for (Avaliacao av : historico) {
            String nomeFormatado = av.titulo.trim();
            notasPorFilme.putIfAbsent(nomeFormatado, new ArrayList<>());
            notasPorFilme.get(nomeFormatado).add(av.nota);

            if (av.posterUrl != null && !av.posterUrl.isEmpty()) {
                capasPorFilme.put(nomeFormatado, av.posterUrl);
            }
        }

        List<ResumoFilme> resultado = new ArrayList<>();
        for (Map.Entry<String, List<Double>> entry : notasPorFilme.entrySet()) {
            List<Double> notas = entry.getValue();
            double soma = 0;
            for (double n : notas) soma += n;
            double media = soma / notas.size();
            String capa = capasPorFilme.getOrDefault(entry.getKey(), "");
            resultado.add(new ResumoFilme(entry.getKey(), media, notas.size(), capa));
        }

        return resultado;
    }

    @GetMapping("/buscar-capa")
    public Map<String, String> buscarCapaPreview(@RequestParam String titulo) {
        String posterUrl = buscarCapaNoTmdb(titulo);
        return Collections.singletonMap("posterUrl", posterUrl);
    }

    
            private String buscarCapaNoTmdb(String titulo) {
        try {
            String tituloCodificado = URLEncoder.encode(titulo.trim(), StandardCharsets.UTF_8);
            String dominioApi = "api." + "themoviedb.org";
            String caminhoBusca = "/3/search/movie?api_key=";
            String url = "https://" + dominioApi + caminhoBusca + tmdbApiKey 
                       + "&query=" + tituloCodificado + "&language=pt-BR";

            RestTemplate restTemplate = new RestTemplate();
            Map<String, Object> resposta = restTemplate.getForObject(url, Map.class);

            if (resposta != null && resposta.containsKey("results")) {
                List<Map<String, Object>> resultados = (List<Map<String, Object>>) resposta.get("results");
                if (!resultados.isEmpty()) {
                    String posterPath = (String) resultados.get(0).get("poster_path");
                    if (posterPath != null && !posterPath.isEmpty()) {
                        String dominioImg = "image." + "tmdb.org";
                        return "https://" + dominioImg + "/t/p/w500" + posterPath;
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Erro ao buscar capa no TMDB: " + e.getMessage());
        }
        return "";
    }

        
}



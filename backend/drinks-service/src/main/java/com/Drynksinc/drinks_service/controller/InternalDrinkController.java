public record RatingUpdate(@DecimalMin("0") @DecimalMax("5") double avgRating,
                           @Min(0) int ratingCount) {}

@RestController
@RequestMapping("/internal/drinks")
public class InternalDrinkController {

    private final DrinkRepository repo;
    private final byte[] secret;

    public InternalDrinkController(DrinkRepository repo, @Value("${app.internal.secret}") String secret) {
        this.repo = repo;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @PutMapping("/{id}/rating")
    public void updateRating(@PathVariable Long id,
                             @RequestHeader(value = "X-Internal-Key", required = false) String key,
                             @Valid @RequestBody RatingUpdate body) {
        // constant-time comparison so response timing can't be used to guess the key
        if (key == null || !MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), secret)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Segredo interno em falta ou errado.");
        }
        Drink d = repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "A bebida não existe."));
        d.setAvgRating(body.avgRating());
        d.setRatingCount(body.ratingCount());
        repo.save(d);
    }
}
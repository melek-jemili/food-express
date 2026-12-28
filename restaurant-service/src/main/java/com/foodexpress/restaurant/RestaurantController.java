package com.foodexpress.restaurant;

import com.foodexpress.restaurant.config.AuthUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class RestaurantController {
  private final RestaurantRepository restaurants;
  private final CategoryRepository categories;
  private final DishRepository dishes;

  public RestaurantController(RestaurantRepository r, CategoryRepository c, DishRepository d) {
    this.restaurants = r;
    this.categories = c;
    this.dishes = d;
  }

  public record RestaurantRequest(@NotBlank String name, String description, @NotBlank String address) {}
  public record CategoryRequest(@NotBlank String name) {}
  public record DishRequest(@NotBlank String name, String description, @NotNull @DecimalMin("0.0") BigDecimal price, Long categoryId) {}
  public record AvailabilityRequest(boolean available) {}
  public record ActiveRequest(boolean active) {}
  public record RestaurantDetail(Restaurant restaurant, List<Category> categories, List<Dish> dishes) {}

  private ResponseStatusException notFound(String what) { return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " introuvable"); }

  /** Controle d'acces sur la ressource : proprietaire du restaurant ou ADMIN. */
  private Restaurant owned(Long restaurantId, JwtAuthenticationToken auth) {
    Restaurant r = restaurants.findById(restaurantId).orElseThrow(() -> notFound("Restaurant"));
    if (!AuthUtil.isAdmin(auth) && !r.ownerSubject.equals(AuthUtil.sub(auth)))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce restaurant ne vous appartient pas");
    return r;
  }

  @PostMapping("/restaurants")
  @PreAuthorize("hasAnyRole('RESTAURANT','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Restaurant create(@Valid @RequestBody RestaurantRequest r, JwtAuthenticationToken auth) {
    Restaurant x = new Restaurant();
    x.ownerSubject = AuthUtil.sub(auth);
    x.name = r.name();
    x.description = r.description();
    x.address = r.address();
    return restaurants.save(x);
  }

  @GetMapping("/restaurants")
  public List<Restaurant> list(@RequestParam(required = false) String q) {
    return restaurants.findByActiveTrueAndNameContainingIgnoreCase(q == null ? "" : q);
  }

  @GetMapping("/restaurants/all")
  @PreAuthorize("hasRole('ADMIN')")
  public List<Restaurant> all() { return restaurants.findAll(); }

  @GetMapping("/restaurants/mine")
  @PreAuthorize("hasAnyRole('RESTAURANT','ADMIN')")
  public List<Restaurant> mine(JwtAuthenticationToken auth) { return restaurants.findByOwnerSubject(AuthUtil.sub(auth)); }

  @GetMapping("/restaurants/{id}")
  public RestaurantDetail detail(@PathVariable Long id, JwtAuthenticationToken auth) {
    Restaurant r = restaurants.findById(id).orElseThrow(() -> notFound("Restaurant"));
    boolean privileged = AuthUtil.isAdmin(auth) || r.ownerSubject.equals(AuthUtil.sub(auth));
    if (!r.active && !privileged) throw notFound("Restaurant");
    return new RestaurantDetail(r, categories.findByRestaurantId(id), dishes.findByRestaurantId(id));
  }

  @PutMapping("/restaurants/{id}")
  public Restaurant update(@PathVariable Long id, @Valid @RequestBody RestaurantRequest r, JwtAuthenticationToken auth) {
    Restaurant x = owned(id, auth);
    x.name = r.name();
    x.description = r.description();
    x.address = r.address();
    return restaurants.save(x);
  }

  @PatchMapping("/restaurants/{id}/active")
  @PreAuthorize("hasRole('ADMIN')")
  public Restaurant setActive(@PathVariable Long id, @RequestBody ActiveRequest r) {
    Restaurant x = restaurants.findById(id).orElseThrow(() -> notFound("Restaurant"));
    x.active = r.active();
    return restaurants.save(x);
  }

  @PostMapping("/restaurants/{id}/categories")
  @ResponseStatus(HttpStatus.CREATED)
  public Category addCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest r, JwtAuthenticationToken auth) {
    owned(id, auth);
    Category c = new Category();
    c.restaurantId = id;
    c.name = r.name();
    return categories.save(c);
  }

  @PostMapping("/restaurants/{id}/dishes")
  @ResponseStatus(HttpStatus.CREATED)
  public Dish addDish(@PathVariable Long id, @Valid @RequestBody DishRequest r, JwtAuthenticationToken auth) {
    owned(id, auth);
    Dish d = new Dish();
    d.restaurantId = id;
    return fill(d, r);
  }

  private Dish fill(Dish d, DishRequest r) {
    d.name = r.name();
    d.description = r.description();
    d.price = r.price();
    d.categoryId = r.categoryId();
    return dishes.save(d);
  }

  private Dish dish(Long id) { return dishes.findById(id).orElseThrow(() -> notFound("Plat")); }

  @GetMapping("/dishes/{id}")
  public Dish getDish(@PathVariable Long id) { return dish(id); }

  @PutMapping("/dishes/{id}")
  public Dish updateDish(@PathVariable Long id, @Valid @RequestBody DishRequest r, JwtAuthenticationToken auth) {
    Dish d = dish(id);
    owned(d.restaurantId, auth);
    return fill(d, r);
  }

  @PatchMapping("/dishes/{id}/availability")
  public Dish availability(@PathVariable Long id, @RequestBody AvailabilityRequest r, JwtAuthenticationToken auth) {
    Dish d = dish(id);
    owned(d.restaurantId, auth);
    d.available = r.available();
    return dishes.save(d);
  }

  @DeleteMapping("/dishes/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteDish(@PathVariable Long id, JwtAuthenticationToken auth) {
    Dish d = dish(id);
    owned(d.restaurantId, auth);
    dishes.delete(d);
  }
}

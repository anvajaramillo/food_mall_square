package com.food.mall.square.infrastructure.out.jpa.entity;

import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.infrastructure.out.jpa.converter.OrderStatusConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// "order" is a reserved word in SQL, so the table is called commands
@Entity
@Table(name = "commands")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "date_time", nullable = false)
    private LocalDateTime dateTime;

    @Convert(converter = OrderStatusConverter.class)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    // assigned when an employee takes the order (HU13)
    @Column(name = "chef_id")
    private Long chefId;

    @Column(name = "pin")
    private String pin;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private RestaurantEntity restaurant;

    // Saving the order also saves its dishes
    // - cascade = ALL: saving, updating or deleting the order propagates to its lines,
    // - orphanRemoval = true: a line removed from this list is deleted from the database.
    // - fetch = EAGER: dishes are always loaded with the order, inside the repository call,
    //   so the mapper never touches an uninitialized collection.
    // - @BatchSize: the dishes of up to 50 orders are loaded in one IN (...) query (avoids N+1).
    @Builder.Default
    @BatchSize(size = 50)
    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "command_id", nullable = false)
    private List<OrderDishEntity> dishes = new ArrayList<>();
}
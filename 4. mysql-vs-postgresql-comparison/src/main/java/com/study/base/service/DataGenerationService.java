package com.study.base.service;

import com.study.base.entity.Order;
import com.study.base.entity.OrderItem;
import com.study.base.entity.Payment;
import com.study.base.entity.User;
import com.study.base.repository.OrderItemRepository;
import com.study.base.repository.OrderRepository;
import com.study.base.repository.PaymentRepository;
import com.study.base.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataGenerationService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final Random random = new Random();

    @Transactional
    public void generateLargeDataSet() {
        log.info("대용량 테스트 데이터 생성 시작");

        long startTime = System.currentTimeMillis();

        List<User> users = generateUsers(2000);
        log.info("사용자 2,000명 생성 완료");

        List<Order> orders = generateOrders(users, 20000);
        log.info("주문 20,000건 생성 완료");

        generatePayments(orders);
        log.info("결제 20,000건 생성 완료");

        long endTime = System.currentTimeMillis();
        log.info("테스트 데이터 생성 완료: {}ms", endTime - startTime);
    }

    private List<User> generateUsers(int count) {
        List<User> users = new ArrayList<>();

        for (int i = 1; i <= count; i++) {
            User user = User.builder()
                    .externalId(UUID.randomUUID())
                    .email(String.format("user%05d@example.com", i))
                    .status("ACTIVE")
                    .createdAt(LocalDateTime.now().minusDays(random.nextInt(30)))
                    .build();
            users.add(user);

            if (i % 200 == 0) {
                userRepository.saveAll(users);
                users.clear();
                log.info("사용자 {}명 저장 완료", i);
            }
        }

        if (!users.isEmpty()) {
            userRepository.saveAll(users);
        }

        return userRepository.findAll();
    }

    private List<Order> generateOrders(List<User> users, int count) {
        List<Order> orders = new ArrayList<>();
        List<OrderItem> itemsBuffer = new ArrayList<>();

        for (int i = 1; i <= count; i++) {
            User randomUser = users.get(random.nextInt(users.size()));

            Order order = Order.builder()
                    .externalId(UUID.randomUUID())
                    .user(randomUser)
                    .status(randomStatus())
                    .totalAmount(BigDecimal.valueOf(50 + random.nextInt(5000)))
                    .currency("USD")
                    .metadata(Map.of("source", randomSource(), "device", randomDevice()))
                    .createdAt(LocalDateTime.now().minusDays(random.nextInt(60)))
                    .updatedAt(LocalDateTime.now())
                    .build();
            orders.add(order);

            if (orders.size() % 200 == 0) {
                orderRepository.saveAll(orders);
                attachItemsForOrders(orders, itemsBuffer);
                orders.clear();
                itemsBuffer.clear();
                log.info("주문 {}건 저장 완료", i);
            }
        }

        if (!orders.isEmpty()) {
            orderRepository.saveAll(orders);
            attachItemsForOrders(orders, itemsBuffer);
        }

        if (!itemsBuffer.isEmpty()) {
            orderItemRepository.saveAll(itemsBuffer);
        }

        return orderRepository.findAll();
    }

    private void attachItemsForOrders(List<Order> orders, List<OrderItem> itemsBuffer) {
        for (Order order : orders) {
            int itemCount = 1 + random.nextInt(3);
            for (int j = 0; j < itemCount; j++) {
                OrderItem item = OrderItem.builder()
                        .order(order)
                        .productCode("SKU-" + (100 + random.nextInt(900)))
                        .quantity(1 + random.nextInt(3))
                        .price(BigDecimal.valueOf(10 + random.nextInt(200)))
                        .createdAt(order.getCreatedAt())
                        .build();
                itemsBuffer.add(item);
            }
        }
        orderItemRepository.saveAll(itemsBuffer);
    }

    private void generatePayments(List<Order> orders) {
        List<Payment> payments = new ArrayList<>();

        for (Order order : orders) {
            Payment payment = Payment.builder()
                    .order(order)
                    .provider(randomProvider())
                    .status(paymentStatusForOrder(order.getStatus()))
                    .amount(order.getTotalAmount())
                    .metadata(Map.of(
                            "traceId", UUID.randomUUID().toString(),
                            "gatewayCode", randomGatewayCode(),
                            "avs", random.nextBoolean() ? "Y" : "N"))
                    .createdAt(order.getCreatedAt().plusMinutes(random.nextInt(60)))
                    .build();
            payments.add(payment);
        }

        payments.forEach(payment -> payment.getOrder().setPayment(payment));
        paymentRepository.saveAll(payments);
    }

    private String randomStatus() {
        String[] statuses = {"PENDING", "PAID", "FULFILLED", "CANCELLED"};
        return statuses[random.nextInt(statuses.length)];
    }

    private String paymentStatusForOrder(String orderStatus) {
        return switch (orderStatus) {
            case "PENDING" -> "INITIATED";
            case "PAID", "FULFILLED" -> "APPROVED";
            default -> "VOIDED";
        };
    }

    private String randomProvider() {
        String[] providers = {"stripe", "paypal", "adyen"};
        return providers[random.nextInt(providers.length)];
    }

    private String randomSource() {
        String[] sources = {"web", "mobile", "pos"};
        return sources[random.nextInt(sources.length)];
    }

    private String randomDevice() {
        String[] devices = {"ios", "android", "desktop"};
        return devices[random.nextInt(devices.length)];
    }

    private String randomGatewayCode() {
        String[] codes = {"00", "05", "12", "91"};
        return codes[random.nextInt(codes.length)];
    }

    public void clearAllData() {
        paymentRepository.deleteAll();
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.deleteAll();
        log.info("모든 테스트 데이터 삭제 완료");
    }

    public long getUserCount() {
        return userRepository.count();
    }

    public long getOrderCount() {
        return orderRepository.count();
    }

    public long getPaymentCount() {
        return paymentRepository.count();
    }
}

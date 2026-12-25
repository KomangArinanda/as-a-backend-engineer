package lab.idp.toko.service;

import java.math.BigDecimal;
import java.util.UUID;
import lab.idp.toko.dto.CreateOrderRequest;
import lab.idp.toko.dto.OrderResponse;
import lab.idp.toko.dto.OrderSummary;
import lab.idp.toko.dto.PageResponse;
import lab.idp.toko.entity.Customer;
import lab.idp.toko.entity.Order;
import lab.idp.toko.mapper.OrderMapper;
import lab.idp.toko.repository.CustomerRepository;
import lab.idp.toko.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final BigDecimal BATAS_ORDER = new BigDecimal("1000000");

    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final OrderMapper mapper;

    public OrderService(OrderRepository orders, CustomerRepository customers, OrderMapper mapper) {
        this.orders = orders;
        this.customers = customers;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> daftar(Pageable pageable) {
        Page<OrderSummary> h = orders.findAll(pageable).map(mapper::toSummary);
        return new PageResponse<>(h.getContent(), h.getNumber(), h.getSize(),
                h.getTotalElements(), h.getTotalPages());
    }

    @Transactional(readOnly = true)
    public OrderResponse detail(Long id) {
        return orders.findDetail(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("order " + id + " tidak ditemukan"));
    }

    @Transactional(readOnly = true)
    public OrderResponse detailNomor(String orderNo) {
        return orders.findDetailByOrderNo(orderNo)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("order " + orderNo + " tidak ditemukan"));
    }

    @Transactional
    public OrderResponse ubahStatus(Long id, String status) {
        Order order = orders.findDetail(id)
                .orElseThrow(() -> new ResourceNotFoundException("order " + id + " tidak ditemukan"));
        order.ubahStatus(status);
        return mapper.toResponse(order);
    }

    @Transactional
    public OrderResponse buat(CreateOrderRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new OrderKosongException();
        }
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "pelanggan " + request.customerId() + " tidak ditemukan"));
        Order order = new Order("ORD-" + UUID.randomUUID().toString().substring(0, 8), customer);
        for (CreateOrderRequest.Item item : request.items()) {
            order.addItem(item.productName(), item.quantity(), item.unitPrice());
        }
        if (order.getTotalAmount().compareTo(BATAS_ORDER) > 0) {
            throw new BatasOrderException();
        }
        return mapper.toResponse(orders.save(order));
    }
}

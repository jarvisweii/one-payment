package com.onepay.order.service.tx;

import com.onepay.order.persistence.entity.OrderEntity;
import com.onepay.order.persistence.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderTxService {

    private final OrderRepository orderRepository;

    @Transactional(rollbackFor = Exception.class)
    public void save(OrderEntity entity) {
        orderRepository.save(entity);
    }
}

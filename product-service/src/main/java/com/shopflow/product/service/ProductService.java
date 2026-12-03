package com.shopflow.product.service;

import com.shopflow.product.dto.ProductResponse;
import com.shopflow.product.entity.Product;
import com.shopflow.product.mapper.ProductMapper;
import com.shopflow.product.repository.ProductRepository;
import org.springframework.stereotype.Service;

import com.shopflow.product.dto.ProductRequest;
import com.shopflow.product.entity.Product;
import org.springframework.transaction.annotation.Transactional;

import com.shopflow.product.exception.DuplicateSkuException;
import org.springframework.dao.DataIntegrityViolationException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        Product product = new Product(
                request.name(),
                request.description(),
                request.sku(),
                request.price()
        );

        try {
            Product savedProduct =
                    productRepository.saveAndFlush(product);

            return ProductMapper.toResponse(savedProduct);

        } catch (DataIntegrityViolationException exception) {

            Throwable cause = exception.getCause();

            while (cause != null) {

                if (cause instanceof ConstraintViolationException violation
                        && "products_sku_key".equals(
                        violation.getConstraintName())) {

                    throw new DuplicateSkuException(request.sku());
                }

                cause = cause.getCause();
            }

            throw exception;
        }
    }
}
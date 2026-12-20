package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coffee.common.BusinessException;
import com.coffee.dto.CartAddDTO;
import com.coffee.dto.CartUpdateDTO;
import com.coffee.dto.CartVO;
import com.coffee.entity.Cart;
import com.coffee.entity.Category;
import com.coffee.entity.Product;
import com.coffee.entity.SpecOption;
import com.coffee.mapper.CartMapper;
import com.coffee.mapper.CategoryMapper;
import com.coffee.mapper.ProductMapper;
import com.coffee.service.CartService;
import com.coffee.service.ProductService;
import com.coffee.service.SpecService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartServiceImpl implements CartService {

    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final ProductService productService;
    private final SpecService specService;
    private final CategoryMapper categoryMapper;

    public CartServiceImpl(CartMapper cartMapper, ProductMapper productMapper,
                           ProductService productService, SpecService specService,
                           CategoryMapper categoryMapper) {
        this.cartMapper = cartMapper;
        this.productMapper = productMapper;
        this.productService = productService;
        this.specService = specService;
        this.categoryMapper = categoryMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, CartAddDTO dto) {
        Product product = productMapper.selectById(dto.getProductId());
        ensureOnSale(product);
        List<SpecOption> options = specService.resolveOptions(dto.getSpecOptionIds());
        BigDecimal unitPrice = product.getBasePrice().add(specService.sumExtraPrice(options));
        String specText = specService.buildSpecText(options);

        Cart exist = cartMapper.selectOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, dto.getProductId())
                .eq(Cart::getSpecOptionIds, dto.getSpecOptionIds()));
        if (exist != null) {
            int newQuantity = exist.getQuantity() + dto.getQuantity();
            checkStock(product, newQuantity);
            // 同步刷新规格文案与当前单价，避免后台改价后仍沿用旧快照
            exist.setQuantity(newQuantity);
            exist.setUnitPrice(unitPrice);
            exist.setSpecText(specText);
            cartMapper.updateById(exist);
        } else {
            checkStock(product, dto.getQuantity());
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setProductId(dto.getProductId());
            cart.setSpecOptionIds(dto.getSpecOptionIds());
            cart.setSpecText(specText);
            cart.setUnitPrice(unitPrice);
            cart.setQuantity(dto.getQuantity());
            cartMapper.insert(cart);
        }
    }

    @Override
    public List<CartVO> list(Long userId) {
        List<Cart> carts = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .orderByDesc(Cart::getUpdatedAt));
        return carts.stream().map(this::toCartVO).toList();
    }

    private CartVO toCartVO(Cart cart) {
        Product product = productMapper.selectById(cart.getProductId());
        CartVO vo = new CartVO();
        vo.setId(cart.getId());
        vo.setUserId(cart.getUserId());
        vo.setProductId(cart.getProductId());
        vo.setProductName(product != null ? product.getName() : "商品已删除");
        vo.setImageUrl(product != null ? product.getImageUrl() : null);
        vo.setSpecOptionIds(cart.getSpecOptionIds());
        vo.setSpecText(cart.getSpecText());
        BigDecimal unitPrice = cart.getUnitPrice() != null ? cart.getUnitPrice() : BigDecimal.ZERO;
        vo.setUnitPrice(unitPrice);
        vo.setQuantity(cart.getQuantity());
        vo.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(cart.getQuantity())));
        vo.setUpdatedAt(cart.getUpdatedAt());
        vo.setAvailable(true);
        vo.setUnavailableReason(null);

        if (product == null) {
            vo.setAvailable(false);
            vo.setUnavailableReason("【" + vo.getProductName() + "】商品已删除，请移除后重新选购");
            return vo;
        }
        if (product.getStatus() == null || product.getStatus() != 1) {
            vo.setAvailable(false);
            vo.setUnavailableReason("【" + product.getName() + "】商品已下架，请移除后重新选购");
            return vo;
        }
        Category category = categoryMapper.selectById(product.getCategoryId());
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            vo.setAvailable(false);
            vo.setUnavailableReason("【" + product.getName() + "】商品所属分类已停用，请移除后重新选购");
            return vo;
        }
        try {
            // 以商品当前基础价 + 当前规格加价实时重算，而不是信任加购时的旧单价
            List<SpecOption> options = specService.resolveOptions(cart.getSpecOptionIds());
            unitPrice = product.getBasePrice().add(specService.sumExtraPrice(options));
            vo.setUnitPrice(unitPrice);
            vo.setSpecText(specService.buildSpecText(options));
            vo.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(cart.getQuantity())));
        } catch (BusinessException e) {
            vo.setAvailable(false);
            vo.setUnavailableReason("【" + product.getName() + "】所选规格已失效，请移除后重新选购");
            return vo;
        }
        if (product.getDailyStock() == null || product.getDailyStock() < cart.getQuantity()) {
            vo.setAvailable(false);
            vo.setUnavailableReason("【" + product.getName() + "】库存不足，当前仅剩 "
                    + (product.getDailyStock() == null ? 0 : product.getDailyStock()) + " 份，请调整数量");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuantity(Long userId, Long cartId, CartUpdateDTO dto) {
        Cart cart = getOwnedCart(userId, cartId);
        Product product = productMapper.selectById(cart.getProductId());
        ensureOnSale(product);
        checkStock(product, dto.getQuantity());
        cart.setQuantity(dto.getQuantity());
        cartMapper.updateById(cart);
    }

    @Override
    public void remove(Long userId, Long cartId) {
        Cart cart = getOwnedCart(userId, cartId);
        cartMapper.deleteById(cart.getId());
    }

    @Override
    public void clear(Long userId) {
        cartMapper.delete(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));
    }

    @Override
    public BigDecimal totalAmount(List<CartVO> carts) {
        // 仅合计仍可购买的商品；失效行由前端提示移除，后端下单时也会拒绝
        return carts.stream()
                .filter(cart -> Boolean.TRUE.equals(cart.getAvailable()))
                .map(CartVO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Cart getOwnedCart(Long userId, Long cartId) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BusinessException("购物车条目不存在");
        }
        return cart;
    }

    private void ensureOnSale(Product product) {
        if (product == null || product.getStatus() == null || product.getStatus() != 1) {
            throw new BusinessException("商品已下架或不存在");
        }
        Category category = categoryMapper.selectById(product.getCategoryId());
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException("商品已下架或不存在");
        }
    }

    private void checkStock(Product product, int quantity) {
        if (product.getDailyStock() == null || product.getDailyStock() < quantity) {
            throw new BusinessException("【" + product.getName() + "】库存不足，当前仅剩 "
                    + (product.getDailyStock() == null ? 0 : product.getDailyStock()) + " 份");
        }
    }
}

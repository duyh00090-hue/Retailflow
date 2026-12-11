package com.hust.project2.retail_tax_management.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hust.project2.retail_tax_management.entity.Invoice;
import com.hust.project2.retail_tax_management.entity.InvoiceDetail;
import com.hust.project2.retail_tax_management.entity.Product;
import com.hust.project2.retail_tax_management.repository.InvoiceDetailRepository;
import com.hust.project2.retail_tax_management.repository.InvoiceRepository;
import com.hust.project2.retail_tax_management.repository.ProductRepository;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class InvoiceService {
	


	@Autowired
	private InvoiceDetailRepository invoiceDetailRepository;


    @Autowired
    private InvoiceRepository invoiceRepository;


    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private AuditLogService auditLogService;


    // Lấy danh sách hóa đơn
    public List<Invoice> getAllInvoices(){

        return invoiceRepository.findAll();

    }



    // Lưu hóa đơn + chi tiết + trừ kho
    @Transactional
    public Invoice saveInvoice(Invoice invoice){


        double total = 0;



        for(InvoiceDetail detail : invoice.getDetails()){


            Product product =
                    productRepository
                    .findById(
                        detail.getProduct().getId()
                    )
                    .orElse(null);



            if(product == null){

                throw new RuntimeException(
                    "Không tìm thấy sản phẩm"
                );

            }



            Integer quantity =
                    detail.getQuantity();



            if(quantity > product.getQuantity()){


                throw new RuntimeException(
                    "Sản phẩm "
                    + product.getName()
                    + " không đủ tồn kho"
                );

            }



            // lấy giá hiện tại
            detail.setPrice(
                    product.getPrice()
            );



            // tính thành tiền
            double subtotal =
                    product.getPrice()
                    * quantity;



            detail.setSubtotal(subtotal);



            // gán quan hệ
            detail.setInvoice(invoice);



            // trừ kho
            product.setQuantity(
                    product.getQuantity()
                    - quantity
            );



            productRepository.save(product);



            total += subtotal;


        }



        invoice.setTotal(total);



        return invoiceRepository.save(invoice);

    }
    



    // tìm hóa đơn
    public Invoice getInvoiceById(Long id){

        return invoiceRepository
                .findById(id)
                .orElse(null);

    }



    // xóa
    public void deleteInvoice(Long id){

        invoiceRepository.deleteById(id);

    }
    @Transactional
    public void deleteAll() {
    	

        invoiceDetailRepository.deleteAll();

        invoiceRepository.deleteAll();

    }
    
    @Transactional
    public void cancelInvoice(Long id) {


        Invoice invoice = invoiceRepository
                .findById(id)
                .orElseThrow(() ->
                    new RuntimeException("Không tìm thấy hóa đơn")
                );


        // nếu đã hủy rồi thì không làm nữa
        if(invoice.getStatus().equals("Đã hủy")){
            return;
        }


        // trả lại hàng vào kho
        for(InvoiceDetail detail : invoice.getDetails()){


            Product product =
                    detail.getProduct();


            product.setQuantity(
                    product.getQuantity()
                    + detail.getQuantity()
            );


            productRepository.save(product);

        }



        // đổi trạng thái
        invoice.setStatus("Đã hủy");


        invoiceRepository.save(invoice);

    }    


}
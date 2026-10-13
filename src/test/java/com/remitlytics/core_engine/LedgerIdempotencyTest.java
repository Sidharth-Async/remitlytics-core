package com.remitlytics.core_engine;

import com.remitlytics.core_engine.model.entities.*;
import com.remitlytics.core_engine.model.enums.InvoiceStatus;
import com.remitlytics.core_engine.repository.*;
import com.remitlytics.core_engine.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/remitlytics_test",
        "spring.datasource.username=remit_admin",
        "spring.datasource.password=admin_secure_password123",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true"
})
class LedgerIdempotencyTest {

    // 1. The real Postgres database the test runs against

    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    // 2. The things the test needs access to
    @Autowired LedgerService ledgerService;
    @Autowired TenantRepository tenantRepository;
    @Autowired OrganizationRepository organizationRepository;
    @Autowired ClientRepository clientRepository;
    @Autowired InvoiceRepository invoiceRepository;
    @Autowired LedgerAccountRepository ledgerAccountRepository;
    @Autowired LedgerTransactionRepository transactionRepository;
    @Autowired LedgerEntryRepository entryRepository;

    // 3. Empty the tables before each test (children first)
    @BeforeEach
    void cleanUp() {
        entryRepository.deleteAll();
        transactionRepository.deleteAll();
        ledgerAccountRepository.deleteAll();
        invoiceRepository.deleteAll();
        clientRepository.deleteAll();
        organizationRepository.deleteAll();
        tenantRepository.deleteAll();
    }

    // 4. Test 1: same payment recorded twice
    @Test
    void recordingTheSamePaymentTwiceCreatesOneTransaction() {
        Invoice invoice = createTestInvoice();

        ledgerService.recordInvoicePayment(invoice);
        ledgerService.recordInvoicePayment(invoice);

        assertEquals(1, transactionRepository.count());
        assertEquals(2, entryRepository.count());
    }

    // 5. Test 2: two calls at the same moment
    @Test
    void twoConcurrentCallsStillCreateOneTransaction() throws Exception {
        Invoice invoice = createTestInvoice();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Void>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    ledgerService.recordInvoicePayment(invoice);
                    return null;
                }));
            }
            start.countDown();

            for (Future<Void> f : futures) {
                try {
                    f.get();
                } catch (ExecutionException e) {
                    System.out.println("A thread failed with: " + e.getCause());
                }
            }
        } finally {
            pool.shutdown();
        }

        assertEquals(1, transactionRepository.count());
        assertEquals(2, entryRepository.count());
        assertEquals(2, ledgerAccountRepository.count());
    }

    // 6. The helper: creates everything an invoice needs
    private Invoice createTestInvoice() {
        Tenant tenant = new Tenant();
        tenant.setCompanyName("Idempotency Test Tenant");
        tenant = tenantRepository.save(tenant);

        Organization org = new Organization();
        org.setName("Test Org");
        org = organizationRepository.save(org);

        Client client = new Client();
        client.setOrganization(org);
        client.setName("Test Client");
        client.setEmail("client@example.com");
        client = clientRepository.save(client);

        Invoice invoice = new Invoice();
        invoice.setTenant(tenant);
        invoice.setClient(client);
        invoice.setAmountCents(10000L);
        invoice.setPlatformFeeCents(0L);
        invoice.setTaxCents(0L);
        invoice.setTotalCents(10000L);
        invoice.setStatus(InvoiceStatus.PAID); // use a real value from your enum
        invoice.setDueDate(LocalDate.now().plusDays(30));
        return invoiceRepository.save(invoice);
    }
}
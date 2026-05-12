contract PurchaseAgreement {
  parties {
    buyer: "0x742d35Cc6634C0532925a3b8D0Ac6bc4ab5c0000"
    seller: "0x8ba1f109551bD432803012645Ac136ddd64DBA72"
  }
  
  terms {
    item: "Premium Laptop Computer"
    price: "2500000000000000000"
    delivery_date: "2024-02-15"
    payment_deadline: "2024-01-30"
    warranty_period: "365"
  }
  
  conditions {
    payment_required: true
    delivery_confirmation: true
    quality_assurance: true
    return_policy: true
  }
  
  penalties {
    late_delivery: "100000000000000000"
    non_payment: "contract_cancellation"
    quality_issues: "full_refund"
  }
  
  dispute_resolution {
    arbitrator: "0x1234567890123456789012345678901234567890"
    arbitration_fee: "50000000000000000"
    resolution_period: "14"
  }
}

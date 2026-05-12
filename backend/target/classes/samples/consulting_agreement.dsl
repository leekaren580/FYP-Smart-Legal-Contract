contract ConsultingAgreement {
  parties {
    client: "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
    consultant: "0xbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
  }
  
  terms {
    service_description: "Blockchain Development Services"
    hourly_rate: "200000000000000000"
    max_hours: "160"
    start_date: "2024-01-15"
    end_date: "2024-04-15"
  }
  
  conditions {
    payment_required: true
    milestone_based: true
    intellectual_property: true
    confidentiality: true
  }
  
  penalties {
    late_delivery: "50000000000000000"
    scope_creep: "additional_billing"
  }
  
  dispute_resolution {
    arbitrator: "0xcccccccccccccccccccccccccccccccccccccccc"
    arbitration_fee: "75000000000000000"
  }
}

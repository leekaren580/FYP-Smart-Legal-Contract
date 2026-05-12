contract EmploymentContract {
  parties {
    employer: "0x1234567890123456789012345678901234567890"
    employee: "0x9876543210987654321098765432109876543210"
  }
  
  terms {
    position: "Senior Software Engineer"
    salary: "5000000000000000000"
    start_date: "2024-01-01"
    end_date: "2024-12-31"
    payment_frequency: "2592000"
  }
  
  conditions {
    payment_required: true
    performance_review: true
    confidentiality: true
    non_compete: false
  }
  
  penalties {
    early_termination: "1000000000000000000"
    breach_of_contract: "2000000000000000000"
  }
  
  dispute_resolution {
    arbitrator: "0xabcdefabcdefabcdefabcdefabcdefabcdefabcd"
    arbitration_fee: "100000000000000000"
  }
}

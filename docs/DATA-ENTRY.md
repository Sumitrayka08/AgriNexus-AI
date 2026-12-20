# AgriNexus AI — Schemes & MSP Data Entry Guide

AgriNexus AI **never invents government scheme deadlines or Minimum Support Prices (MSP)**. By default:
- `schemes` contains only clearly labelled `SAMPLE - verify at the official portal` demonstration templates.
- `msp_prices` starts completely empty until an Administrator imports or enters verified figures from official Government of India / State Agriculture notifications.

## Official Sources to Consult
- **PM-KISAN**: https://pmkisan.gov.in/
- **PMFBY Crop Insurance**: https://pmfby.gov.in/
- **Telangana Agriculture Portal**: https://agri.telangana.gov.in/
- **Commission for Agricultural Costs & Prices (CACP / MSP)**: https://cacp.dacnet.nic.in/

## CSV Import Format (`Admin -> Schemes & MSP`)
Columns (header row supported):
```csv
code,name,state,crop,deadline,officialUrl,sourceNote,benefitSummary
TG-RABI-PADDY-2027,Telangana Rabi Support,Telangana,Rice,2027-03-15,https://agri.telangana.gov.in/,GO Ms No Verified,Direct input support per verified notification
```

Every record MUST include `officialUrl` and `sourceNote`. Update `lastVerifiedOn` whenever guidelines or deadlines change.

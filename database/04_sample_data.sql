-- SalesFlow | 04 - DEMO sample data (optional). Requires 03_reference_data.sql first.
-- All demo users share the password: Password@123
USE salesflow;
SET NAMES utf8mb4;

INSERT INTO users (id, full_name, email, username, password_hash, phone, role_id, manager_id, active, audit_access, created_at, updated_at) VALUES
  (2, 'Priya Menon', 'priya.menon@salesflow.local', 'manager1', '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 98200 10002', 2, NULL, 1, 1, NOW(), NOW()),
  (3, 'Rahul Deshmukh', 'rahul.deshmukh@salesflow.local', 'manager2', '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 98200 10003', 2, NULL, 1, 0, NOW(), NOW()),
  (4, 'Anita Kulkarni', 'anita.kulkarni@salesflow.local', 'exec1', '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 98200 10004', 3, 2, 1, 0, NOW(), NOW()),
  (5, 'Vikram Shah', 'vikram.shah@salesflow.local', 'exec2', '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 98200 10005', 3, 2, 1, 0, NOW(), NOW()),
  (6, 'Sneha Patil', 'sneha.patil@salesflow.local', 'exec3', '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 98200 10006', 3, 3, 1, 0, NOW(), NOW()),
  (7, 'Arjun Nair', 'arjun.nair@salesflow.local', 'exec4', '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 98200 10007', 3, 3, 1, 0, NOW(), NOW());

INSERT INTO customers (id, customer_name, company, email, email_normalized, phone, phone_normalized, industry, address, status, owner_id, created_by_id, notes, preferences, requirements, created_at, updated_at) VALUES
  (1, 'Meera Joshi', 'Joshi Textiles Pvt Ltd', 'meera@joshitextiles.example', 'meera@joshitextiles.example', '+91 98901 11001', '9890111001', 'Manufacturing', 'MIDC Bhosari, Pune', 'HIGH_VALUE', 4, 4, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 102 DAY - INTERVAL 0 HOUR, NOW()),
  (2, 'Sandeep Rao', 'Rao Logistics', 'sandeep@raologistics.example', 'sandeep@raologistics.example', '+91 98901 11002', '9890111002', 'Logistics', 'Hinjewadi Phase 2, Pune', 'REGULAR', 4, 4, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 58 DAY - INTERVAL 0 HOUR, NOW()),
  (3, 'Neha Kapoor', 'BrightPath Academy', 'neha@brightpath.example', 'neha@brightpath.example', '+91 98901 11003', '9890111003', 'Education', 'Baner Road, Pune', 'ACTIVE', 5, 5, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 121 DAY - INTERVAL 0 HOUR, NOW()),
  (4, 'Imran Sheikh', 'Sheikh Retail Mart', 'imran@sheikhretail.example', 'imran@sheikhretail.example', '+91 98901 11004', '9890111004', 'Retail', 'FC Road, Pune', 'ACTIVE', 5, 5, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 186 DAY - INTERVAL 0 HOUR, NOW()),
  (5, 'Kavita Iyer', 'MediCore Clinics', 'kavita@medicore.example', 'kavita@medicore.example', '+91 98901 11005', '9890111005', 'Healthcare', 'Kothrud, Pune', 'NEW', 6, 6, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 32 DAY - INTERVAL 0 HOUR, NOW()),
  (6, 'Rohan Bhatia', 'Bhatia Finserv', 'rohan@bhatiafinserv.example', 'rohan@bhatiafinserv.example', '+91 98901 11006', '9890111006', 'Finance', 'Nariman Point, Mumbai', 'ACTIVE', 6, 6, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 38 DAY - INTERVAL 0 HOUR, NOW()),
  (7, 'Divya Menon', 'CloudNest Technologies', 'divya@cloudnest.example', 'divya@cloudnest.example', '+91 98901 11007', '9890111007', 'IT & Software', 'Magarpatta, Pune', 'REGULAR', 7, 7, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 157 DAY - INTERVAL 0 HOUR, NOW()),
  (8, 'Harsh Vora', 'Vora Realty', 'harsh@vorarealty.example', 'harsh@vorarealty.example', '+91 98901 11008', '9890111008', 'Real Estate', 'Andheri East, Mumbai', 'NEW', 7, 7, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 44 DAY - INTERVAL 0 HOUR, NOW()),
  (9, 'Pooja Sawant', 'Sawant Hospitality', 'pooja@sawanthotels.example', 'pooja@sawanthotels.example', '+91 98901 11009', '9890111009', 'Hospitality', 'Lonavala', 'INACTIVE', 4, 4, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 113 DAY - INTERVAL 0 HOUR, NOW()),
  (10, 'Nikhil Gupta', 'Gupta Components', 'nikhil@guptacomponents.example', 'nikhil@guptacomponents.example', '+91 98901 11010', '9890111010', 'Manufacturing', 'Chakan, Pune', 'ACTIVE', 5, 5, 'Key account contact.', 'Prefers email follow-ups in the morning.', 'Needs annual support contract.', NOW() - INTERVAL 169 DAY - INTERVAL 0 HOUR, NOW());

INSERT INTO leads (id, lead_name, company, email, email_normalized, phone, phone_normalized, source_id, industry, location, requirement, budget, priority, status, owner_id, assigned_by_id, created_by_id, converted_customer_id, created_at, updated_at) VALUES
  (1, 'Aditya Verma', 'Verma Tech', 'aditya.verma@vermatech.example', 'aditya.verma@vermatech.example', '+91 924779 25439', '2477925439', 5, 'Retail', 'Pimpri', 'Looking for CRM/ERP support and annual maintenance.', 120000, 'HIGH', 'NEW', 4, 2, 4, NULL, NOW() - INTERVAL 75 DAY - INTERVAL 0 HOUR, NOW()),
  (2, 'Bhavna Shah', 'Shah Pharma', 'bhavna.shah@shahpharma.example', 'bhavna.shah@shahpharma.example', '+91 968491 34624', '6849134624', 3, 'Manufacturing', 'Pimpri', 'Looking for CRM/ERP support and annual maintenance.', 50000, 'HIGH', 'PROPOSAL_NEGOTIATION', 5, 2, 5, NULL, NOW() - INTERVAL 80 DAY - INTERVAL 0 HOUR, NOW()),
  (3, 'Chirag Mehta', 'Mehta Steel', 'chirag.mehta@mehtasteel.example', 'chirag.mehta@mehtasteel.example', '+91 931073 99181', '3107399181', 5, 'Logistics', 'Nashik', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'LOW', 'CONVERTED', 6, 3, 6, 8, NOW() - INTERVAL 47 DAY - INTERVAL 0 HOUR, NOW()),
  (4, 'Deepa Nambiar', 'Nambiar Foods', 'deepa.nambiar@nambiarfoods.example', 'deepa.nambiar@nambiarfoods.example', '+91 940641 33562', '4064133562', 6, 'Education', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 800000, 'MEDIUM', 'CONTACTED', 7, 3, 7, NULL, NOW() - INTERVAL 68 DAY - INTERVAL 0 HOUR, NOW()),
  (5, 'Esha Reddy', 'Reddy Infra', 'esha.reddy@reddyinfra.example', 'esha.reddy@reddyinfra.example', '+91 960653 68829', '6065368829', 3, 'Manufacturing', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 800000, 'LOW', 'NEW', 4, 2, 4, NULL, NOW() - INTERVAL 22 DAY - INTERVAL 0 HOUR, NOW()),
  (6, 'Farhan Ali', 'Ali Motors', 'farhan.ali@alimotors.example', 'farhan.ali@alimotors.example', '+91 987553 29920', '8755329920', 4, 'Logistics', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 50000, 'MEDIUM', 'QUALIFIED', 5, 2, 5, NULL, NOW() - INTERVAL 44 DAY - INTERVAL 0 HOUR, NOW()),
  (7, 'Gauri Kulkarni', 'Kulkarni Labs', 'gauri.kulkarni@kulkarnilabs.example', 'gauri.kulkarni@kulkarnilabs.example', '+91 981154 87905', '8115487905', 4, 'Real Estate', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 50000, 'MEDIUM', 'QUALIFIED', 6, 3, 6, NULL, NOW() - INTERVAL 61 DAY - INTERVAL 0 HOUR, NOW()),
  (8, 'Hemant Pawar', 'Pawar Agro', 'hemant.pawar@pawaragro.example', 'hemant.pawar@pawaragro.example', '+91 981395 18519', '8139518519', 1, 'Retail', 'Pimpri', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'MEDIUM', 'CONTACTED', 7, 3, 7, NULL, NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR, NOW()),
  (9, 'Isha Malhotra', 'Malhotra Retail', 'isha.malhotra@malhotraretail.example', 'isha.malhotra@malhotraretail.example', '+91 978454 12957', '7845412957', 4, 'Finance', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 800000, 'HIGH', 'DISQUALIFIED', 4, 2, 4, NULL, NOW() - INTERVAL 64 DAY - INTERVAL 0 HOUR, NOW()),
  (10, 'Jayesh Thakkar', 'Thakkar Exports', 'jayesh.thakkar@thakkarexports.example', 'jayesh.thakkar@thakkarexports.example', '+91 916037 47674', '1603747674', 2, 'Education', 'Nagpur', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'LOW', 'QUALIFIED', 5, 2, 5, NULL, NOW() - INTERVAL 11 DAY - INTERVAL 0 HOUR, NOW()),
  (11, 'Komal Jain', 'Jain Packaging', 'komal.jain@jainpackaging.example', 'komal.jain@jainpackaging.example', '+91 927067 62644', '2706762644', 5, 'Retail', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'MEDIUM', 'CONTACTED', 6, 3, 6, NULL, NOW() - INTERVAL 54 DAY - INTERVAL 0 HOUR, NOW()),
  (12, 'Lokesh Yadav', 'Yadav Transport', 'lokesh.yadav@yadavtransport.example', 'lokesh.yadav@yadavtransport.example', '+91 946797 59865', '4679759865', 2, 'Healthcare', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 120000, 'MEDIUM', 'NEW', 7, 3, 7, NULL, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR, NOW()),
  (13, 'Manisha Gokhale', 'Gokhale Clinics', 'manisha.gokhale@gokhaleclinics.example', 'manisha.gokhale@gokhaleclinics.example', '+91 977439 11581', '7743911581', 4, 'Healthcare', 'Nashik', 'Looking for CRM/ERP support and annual maintenance.', 250000, 'HIGH', 'CONTACTED', 4, 2, 4, NULL, NOW() - INTERVAL 19 DAY - INTERVAL 0 HOUR, NOW()),
  (14, 'Nitin Bhosale', 'Bhosale Builders', 'nitin.bhosale@bhosalebuilders.example', 'nitin.bhosale@bhosalebuilders.example', '+91 952978 58398', '5297858398', 5, 'Finance', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 800000, 'HIGH', 'CONTACTED', 5, 2, 5, NULL, NOW() - INTERVAL 59 DAY - INTERVAL 0 HOUR, NOW()),
  (15, 'Omkar Phadke', 'Phadke Software', 'omkar.phadke@phadkesoftware.example', 'omkar.phadke@phadkesoftware.example', '+91 999197 83304', '9919783304', 4, 'Logistics', 'Nagpur', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'HIGH', 'CONTACTED', 6, 3, 6, NULL, NOW() - INTERVAL 62 DAY - INTERVAL 0 HOUR, NOW()),
  (16, 'Payal Agarwal', 'Agarwal Traders', 'payal.agarwal@agarwaltraders.example', 'payal.agarwal@agarwaltraders.example', '+91 974961 18158', '7496118158', 2, 'Manufacturing', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'MEDIUM', 'PROPOSAL_NEGOTIATION', 7, 3, 7, NULL, NOW() - INTERVAL 15 DAY - INTERVAL 0 HOUR, NOW()),
  (17, 'Qasim Khan', 'Khan Hospitality', 'qasim.khan@khanhospitality.example', 'qasim.khan@khanhospitality.example', '+91 944886 16891', '4488616891', 1, 'IT & Software', 'Pimpri', 'Looking for CRM/ERP support and annual maintenance.', 120000, 'HIGH', 'NEW', 4, 2, 4, NULL, NOW() - INTERVAL 47 DAY - INTERVAL 0 HOUR, NOW()),
  (18, 'Ritu Saxena', 'Saxena Edu', 'ritu.saxena@saxenaedu.example', 'ritu.saxena@saxenaedu.example', '+91 972813 19216', '7281319216', 2, 'Logistics', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 250000, 'MEDIUM', 'DISQUALIFIED', 5, 2, 5, NULL, NOW() - INTERVAL 78 DAY - INTERVAL 0 HOUR, NOW()),
  (19, 'Sagar Dhumal', 'Dhumal Dairy', 'sagar.dhumal@dhumaldairy.example', 'sagar.dhumal@dhumaldairy.example', '+91 947270 26101', '4727026101', 1, 'Real Estate', 'Nagpur', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'LOW', 'LOST', 6, 3, 6, NULL, NOW() - INTERVAL 40 DAY - INTERVAL 0 HOUR, NOW()),
  (20, 'Tanvi Rane', 'Rane Auto', 'tanvi.rane@raneauto.example', 'tanvi.rane@raneauto.example', '+91 918728 23393', '1872823393', 6, 'Finance', 'Nashik', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'MEDIUM', 'QUALIFIED', 7, 3, 7, NULL, NOW() - INTERVAL 67 DAY - INTERVAL 0 HOUR, NOW()),
  (21, 'Uday Chavan', 'Chavan Plastics', 'uday.chavan@chavanplastics.example', 'uday.chavan@chavanplastics.example', '+91 912336 79239', '1233679239', 3, 'Healthcare', 'Pimpri', 'Looking for CRM/ERP support and annual maintenance.', 50000, 'MEDIUM', 'PROPOSAL_NEGOTIATION', 4, 2, 4, NULL, NOW() - INTERVAL 83 DAY - INTERVAL 0 HOUR, NOW()),
  (22, 'Vaishali Mane', 'Mane Textiles', 'vaishali.mane@manetextiles.example', 'vaishali.mane@manetextiles.example', '+91 998421 44224', '9842144224', 5, 'Finance', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 250000, 'MEDIUM', 'NEW', 5, 2, 5, NULL, NOW() - INTERVAL 69 DAY - INTERVAL 0 HOUR, NOW()),
  (23, 'Wasim Shaikh', 'Shaikh Foods', 'wasim.shaikh@shaikhfoods.example', 'wasim.shaikh@shaikhfoods.example', '+91 965474 53209', '6547453209', 6, 'Education', 'Pimpri', 'Looking for CRM/ERP support and annual maintenance.', 120000, 'MEDIUM', 'LOST', 6, 3, 6, NULL, NOW() - INTERVAL 52 DAY - INTERVAL 0 HOUR, NOW()),
  (24, 'Yash Gaikwad', 'Gaikwad Realty', 'yash.gaikwad@gaikwadrealty.example', 'yash.gaikwad@gaikwadrealty.example', '+91 985739 36203', '8573936203', 5, 'Real Estate', 'Nashik', 'Looking for CRM/ERP support and annual maintenance.', 50000, 'HIGH', 'LOST', 7, 3, 7, NULL, NOW() - INTERVAL 36 DAY - INTERVAL 0 HOUR, NOW()),
  (25, 'Zoya Siddiqui', 'Siddiqui Boutique', 'zoya.siddiqui@siddiquiboutique.example', 'zoya.siddiqui@siddiquiboutique.example', '+91 958343 35381', '5834335381', 6, 'Finance', 'Nagpur', 'Looking for CRM/ERP support and annual maintenance.', 250000, 'MEDIUM', 'CONTACTED', 4, 2, 4, NULL, NOW() - INTERVAL 11 DAY - INTERVAL 0 HOUR, NOW()),
  (26, 'Abhay Kale', 'Kale Engineering', 'abhay.kale@kaleengineering.example', 'abhay.kale@kaleengineering.example', '+91 932523 39733', '3252339733', 4, 'Education', 'Nashik', 'Looking for CRM/ERP support and annual maintenance.', 120000, 'LOW', 'NEW', 5, 2, 5, NULL, NOW() - INTERVAL 80 DAY - INTERVAL 0 HOUR, NOW()),
  (27, 'Bina Trivedi', 'Trivedi Finance', 'bina.trivedi@trivedifinance.example', 'bina.trivedi@trivedifinance.example', '+91 972410 72845', '7241072845', 6, 'Finance', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 50000, 'LOW', 'CONVERTED', 6, 3, 6, 10, NOW() - INTERVAL 26 DAY - INTERVAL 0 HOUR, NOW()),
  (28, 'Chetan Sonawane', 'Sonawane Tools', 'chetan.sonawane@sonawanetools.example', 'chetan.sonawane@sonawanetools.example', '+91 958932 66875', '5893266875', 6, 'Finance', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 400000, 'LOW', 'NEW', 7, 3, 7, NULL, NOW() - INTERVAL 52 DAY - INTERVAL 0 HOUR, NOW()),
  (29, 'Dhruv Anand', 'Anand Digital', 'dhruv.anand@ananddigital.example', 'dhruv.anand@ananddigital.example', '+91 986120 30821', '8612030821', 2, 'Healthcare', 'Pune', 'Looking for CRM/ERP support and annual maintenance.', 120000, 'LOW', 'QUALIFIED', 4, 2, 4, NULL, NOW() - INTERVAL 84 DAY - INTERVAL 0 HOUR, NOW()),
  (30, 'Ela Fernandes', 'Fernandes Resorts', 'ela.fernandes@fernandesresorts.example', 'ela.fernandes@fernandesresorts.example', '+91 924988 88101', '2498888101', 4, 'Finance', 'Mumbai', 'Looking for CRM/ERP support and annual maintenance.', 800000, 'MEDIUM', 'NEW', 5, 2, 5, NULL, NOW() - INTERVAL 3 DAY - INTERVAL 0 HOUR, NOW());

UPDATE leads SET converted_at = updated_at WHERE status = 'CONVERTED';

INSERT INTO deals (id, title, customer_id, lead_id, owner_id, amount, probability, stage, expected_close_date, source, notes, outcome_reason, final_value, closed_at, last_activity_at, inactive, created_by_id, created_at, updated_at) VALUES
  (1, 'Textile ERP rollout', 1, NULL, 4, 850000, 100, 'Won', NULL, 'Referral', 'Created from demo data.', NULL, 820000, NOW() - INTERVAL 20 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 20 DAY - INTERVAL 0 HOUR, 0, 4, NOW() - INTERVAL 40 DAY - INTERVAL 0 HOUR, NOW()),
  (2, 'Annual support contract', 2, NULL, 4, 240000, 100, 'Won', NULL, 'Website', 'Created from demo data.', NULL, 240000, NOW() - INTERVAL 45 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 45 DAY - INTERVAL 0 HOUR, 0, 4, NOW() - INTERVAL 65 DAY - INTERVAL 0 HOUR, NOW()),
  (3, 'LMS for BrightPath', 3, NULL, 5, 180000, 100, 'Won', NULL, 'Event', 'Created from demo data.', NULL, 175000, NOW() - INTERVAL 75 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 75 DAY - INTERVAL 0 HOUR, 0, 5, NOW() - INTERVAL 95 DAY - INTERVAL 0 HOUR, NOW()),
  (4, 'Retail POS integration', 4, NULL, 5, 320000, 100, 'Won', NULL, 'Campaign', 'Created from demo data.', NULL, 320000, NOW() - INTERVAL 110 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 110 DAY - INTERVAL 0 HOUR, 0, 5, NOW() - INTERVAL 130 DAY - INTERVAL 0 HOUR, NOW()),
  (5, 'Clinic management suite', 5, NULL, 6, 560000, 100, 'Won', NULL, 'Referral', 'Created from demo data.', NULL, 540000, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, 0, 6, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR, NOW()),
  (6, 'Fintech CRM license', 6, NULL, 6, 420000, 0, 'Lost', NULL, 'Website', 'Created from demo data.', 'Price too high', NULL, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR, 0, 6, NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR, NOW()),
  (7, 'Cloud migration', 7, NULL, 7, 950000, 100, 'Won', NULL, 'Referral', 'Created from demo data.', NULL, 930000, NOW() - INTERVAL 55 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 55 DAY - INTERVAL 0 HOUR, 0, 7, NOW() - INTERVAL 75 DAY - INTERVAL 0 HOUR, NOW()),
  (8, 'Realty lead portal', 8, NULL, 7, 300000, 0, 'Lost', NULL, 'Social Media', 'Created from demo data.', 'Chose a competitor', NULL, NOW() - INTERVAL 40 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 40 DAY - INTERVAL 0 HOUR, 0, 7, NOW() - INTERVAL 60 DAY - INTERVAL 0 HOUR, NOW()),
  (9, 'Component tracking system', 10, NULL, 5, 610000, 75, 'Negotiation', CURDATE() + INTERVAL 20 DAY, 'Referral', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR, 0, 5, NOW() - INTERVAL 22 DAY - INTERVAL 0 HOUR, NOW()),
  (10, 'Fleet tracking add-on', 2, NULL, 4, 275000, 50, 'Proposal / Quotation', CURDATE() + INTERVAL 12 DAY, 'Website', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 3 DAY - INTERVAL 0 HOUR, 0, 4, NOW() - INTERVAL 23 DAY - INTERVAL 0 HOUR, NOW()),
  (11, 'Student portal upgrade', 3, NULL, 5, 150000, 25, 'Needs Analysis', CURDATE() + INTERVAL 35 DAY, 'Event', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 5 DAY - INTERVAL 0 HOUR, 0, 5, NOW() - INTERVAL 25 DAY - INTERVAL 0 HOUR, NOW()),
  (12, 'Hotel booking module', 9, NULL, 4, 500000, 10, 'Qualification', CURDATE() + INTERVAL 60 DAY, 'Campaign', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR, 1, 4, NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR, NOW()),
  (13, 'Branch network CRM', 6, NULL, 6, 780000, 75, 'Negotiation', CURDATE() + INTERVAL 8 DAY, 'Referral', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 1 DAY - INTERVAL 0 HOUR, 0, 6, NOW() - INTERVAL 21 DAY - INTERVAL 0 HOUR, NOW()),
  (14, 'Analytics dashboard', 7, NULL, 7, 360000, 50, 'Proposal / Quotation', CURDATE() + INTERVAL 25 DAY, 'Website', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 4 DAY - INTERVAL 0 HOUR, 0, 7, NOW() - INTERVAL 24 DAY - INTERVAL 0 HOUR, NOW()),
  (15, 'Inventory sync', 4, NULL, 5, 210000, 25, 'Needs Analysis', NULL, 'Manual Entry', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 6 DAY - INTERVAL 0 HOUR, 0, 5, NOW() - INTERVAL 26 DAY - INTERVAL 0 HOUR, NOW()),
  (16, 'Clinic expansion pack', 5, NULL, 6, 330000, 10, 'Qualification', CURDATE() + INTERVAL 45 DAY, 'Referral', 'Created from demo data.', NULL, NULL, NULL, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR, 0, 6, NOW() - INTERVAL 22 DAY - INTERVAL 0 HOUR, NOW());

INSERT INTO stage_history (deal_id, from_stage, to_stage, changed_by_id, changed_at) VALUES
  (1, NULL, 'Qualification', 4, NOW() - INTERVAL 40 DAY - INTERVAL 0 HOUR),
  (1, 'Qualification', 'Won', 4, NOW() - INTERVAL 20 DAY - INTERVAL 0 HOUR),
  (2, NULL, 'Qualification', 4, NOW() - INTERVAL 65 DAY - INTERVAL 0 HOUR),
  (2, 'Qualification', 'Won', 4, NOW() - INTERVAL 45 DAY - INTERVAL 0 HOUR),
  (3, NULL, 'Qualification', 5, NOW() - INTERVAL 95 DAY - INTERVAL 0 HOUR),
  (3, 'Qualification', 'Won', 5, NOW() - INTERVAL 75 DAY - INTERVAL 0 HOUR),
  (4, NULL, 'Qualification', 5, NOW() - INTERVAL 130 DAY - INTERVAL 0 HOUR),
  (4, 'Qualification', 'Won', 5, NOW() - INTERVAL 110 DAY - INTERVAL 0 HOUR),
  (5, NULL, 'Qualification', 6, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR),
  (5, 'Qualification', 'Won', 6, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR),
  (6, NULL, 'Qualification', 6, NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR),
  (6, 'Qualification', 'Lost', 6, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR),
  (7, NULL, 'Qualification', 7, NOW() - INTERVAL 75 DAY - INTERVAL 0 HOUR),
  (7, 'Qualification', 'Won', 7, NOW() - INTERVAL 55 DAY - INTERVAL 0 HOUR),
  (8, NULL, 'Qualification', 7, NOW() - INTERVAL 60 DAY - INTERVAL 0 HOUR),
  (8, 'Qualification', 'Lost', 7, NOW() - INTERVAL 40 DAY - INTERVAL 0 HOUR),
  (9, NULL, 'Qualification', 5, NOW() - INTERVAL 22 DAY - INTERVAL 0 HOUR),
  (9, 'Qualification', 'Negotiation', 5, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR),
  (10, NULL, 'Qualification', 4, NOW() - INTERVAL 23 DAY - INTERVAL 0 HOUR),
  (10, 'Qualification', 'Proposal / Quotation', 4, NOW() - INTERVAL 3 DAY - INTERVAL 0 HOUR),
  (11, NULL, 'Qualification', 5, NOW() - INTERVAL 25 DAY - INTERVAL 0 HOUR),
  (11, 'Qualification', 'Needs Analysis', 5, NOW() - INTERVAL 5 DAY - INTERVAL 0 HOUR),
  (12, NULL, 'Qualification', 4, NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR),
  (13, NULL, 'Qualification', 6, NOW() - INTERVAL 21 DAY - INTERVAL 0 HOUR),
  (13, 'Qualification', 'Negotiation', 6, NOW() - INTERVAL 1 DAY - INTERVAL 0 HOUR),
  (14, NULL, 'Qualification', 7, NOW() - INTERVAL 24 DAY - INTERVAL 0 HOUR),
  (14, 'Qualification', 'Proposal / Quotation', 7, NOW() - INTERVAL 4 DAY - INTERVAL 0 HOUR),
  (15, NULL, 'Qualification', 5, NOW() - INTERVAL 26 DAY - INTERVAL 0 HOUR),
  (15, 'Qualification', 'Needs Analysis', 5, NOW() - INTERVAL 6 DAY - INTERVAL 0 HOUR),
  (16, NULL, 'Qualification', 6, NOW() - INTERVAL 22 DAY - INTERVAL 0 HOUR);

INSERT INTO assignment_history (entity_type, entity_id, from_user_id, to_user_id, assigned_by_id, assigned_at) VALUES
  ('LEAD', 1, NULL, 4, 2, NOW() - INTERVAL 1 DAY - INTERVAL 0 HOUR),
  ('LEAD', 2, NULL, 5, 2, NOW() - INTERVAL 52 DAY - INTERVAL 0 HOUR),
  ('LEAD', 3, NULL, 6, 3, NOW() - INTERVAL 47 DAY - INTERVAL 0 HOUR),
  ('LEAD', 4, NULL, 7, 3, NOW() - INTERVAL 42 DAY - INTERVAL 0 HOUR),
  ('LEAD', 5, NULL, 4, 2, NOW() - INTERVAL 7 DAY - INTERVAL 0 HOUR),
  ('LEAD', 6, NULL, 5, 2, NOW() - INTERVAL 34 DAY - INTERVAL 0 HOUR),
  ('LEAD', 7, NULL, 6, 3, NOW() - INTERVAL 48 DAY - INTERVAL 0 HOUR),
  ('LEAD', 8, NULL, 7, 3, NOW() - INTERVAL 60 DAY - INTERVAL 0 HOUR),
  ('LEAD', 9, NULL, 4, 2, NOW() - INTERVAL 9 DAY - INTERVAL 0 HOUR),
  ('LEAD', 10, NULL, 5, 2, NOW() - INTERVAL 28 DAY - INTERVAL 0 HOUR),
  ('LEAD', 11, NULL, 6, 3, NOW() - INTERVAL 56 DAY - INTERVAL 0 HOUR),
  ('LEAD', 12, NULL, 7, 3, NOW() - INTERVAL 13 DAY - INTERVAL 0 HOUR),
  ('LEAD', 13, NULL, 4, 2, NOW() - INTERVAL 53 DAY - INTERVAL 0 HOUR),
  ('LEAD', 14, NULL, 5, 2, NOW() - INTERVAL 56 DAY - INTERVAL 0 HOUR),
  ('LEAD', 15, NULL, 6, 3, NOW() - INTERVAL 14 DAY - INTERVAL 0 HOUR),
  ('LEAD', 16, NULL, 7, 3, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR),
  ('LEAD', 17, NULL, 4, 2, NOW() - INTERVAL 17 DAY - INTERVAL 0 HOUR),
  ('LEAD', 18, NULL, 5, 2, NOW() - INTERVAL 14 DAY - INTERVAL 0 HOUR),
  ('LEAD', 19, NULL, 6, 3, NOW() - INTERVAL 19 DAY - INTERVAL 0 HOUR),
  ('LEAD', 20, NULL, 7, 3, NOW() - INTERVAL 33 DAY - INTERVAL 0 HOUR),
  ('LEAD', 21, NULL, 4, 2, NOW() - INTERVAL 16 DAY - INTERVAL 0 HOUR),
  ('LEAD', 22, NULL, 5, 2, NOW() - INTERVAL 49 DAY - INTERVAL 0 HOUR),
  ('LEAD', 23, NULL, 6, 3, NOW() - INTERVAL 38 DAY - INTERVAL 0 HOUR),
  ('LEAD', 24, NULL, 7, 3, NOW() - INTERVAL 21 DAY - INTERVAL 0 HOUR),
  ('LEAD', 25, NULL, 4, 2, NOW() - INTERVAL 17 DAY - INTERVAL 0 HOUR),
  ('LEAD', 26, NULL, 5, 2, NOW() - INTERVAL 35 DAY - INTERVAL 0 HOUR),
  ('LEAD', 27, NULL, 6, 3, NOW() - INTERVAL 27 DAY - INTERVAL 0 HOUR),
  ('LEAD', 28, NULL, 7, 3, NOW() - INTERVAL 54 DAY - INTERVAL 0 HOUR),
  ('LEAD', 29, NULL, 4, 2, NOW() - INTERVAL 9 DAY - INTERVAL 0 HOUR),
  ('LEAD', 30, NULL, 5, 2, NOW() - INTERVAL 4 DAY - INTERVAL 0 HOUR);

INSERT INTO tasks (title, activity_type, related_entity_type, related_entity_id, assigned_to_id, created_by_id, due_at, priority, status, description, outcome, completed_at, created_at, updated_at) VALUES
  ('Call Aditya Verma', 'Phone Call', 'LEAD', 1, 4, 4, NOW() - INTERVAL 1 DAY - INTERVAL 2 HOUR, 'HIGH', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Send brochure to Bhavna', 'Email', 'LEAD', 2, 5, 5, NOW() - INTERVAL 0 DAY - INTERVAL 3 HOUR, 'MEDIUM', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Product demo for Chirag', 'Product Demo', 'LEAD', 3, 6, 6, NOW() + INTERVAL 0 DAY + INTERVAL 4 HOUR, 'HIGH', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Follow up Deepa on pricing', 'Phone Call', 'LEAD', 4, 7, 7, NOW() + INTERVAL 0 DAY + INTERVAL 1 HOUR, 'MEDIUM', 'IN_PROGRESS', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Site visit - Joshi Textiles', 'Site Visit', 'CUSTOMER', 1, 4, 4, NOW() + INTERVAL 2 DAY + INTERVAL 0 HOUR, 'MEDIUM', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Quarterly review meeting', 'Meeting', 'CUSTOMER', 2, 4, 4, NOW() + INTERVAL 3 DAY + INTERVAL 2 HOUR, 'HIGH', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Negotiation call - Gupta', 'Phone Call', 'DEAL', 9, 5, 5, NOW() + INTERVAL 1 DAY + INTERVAL 1 HOUR, 'HIGH', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Send revised quotation', 'Email', 'DEAL', 10, 4, 4, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR, 'HIGH', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Requirements workshop', 'Meeting', 'DEAL', 11, 5, 5, NOW() + INTERVAL 5 DAY + INTERVAL 0 HOUR, 'MEDIUM', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Contract review - Bhatia', 'Meeting', 'DEAL', 13, 6, 6, NOW() + INTERVAL 1 DAY + INTERVAL 5 HOUR, 'HIGH', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Check-in with CloudNest', 'General Follow-up', 'DEAL', 14, 7, 7, NOW() + INTERVAL 0 DAY + INTERVAL 6 HOUR, 'LOW', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Reconnect with Sawant', 'Phone Call', 'DEAL', 12, 4, 4, NOW() - INTERVAL 5 DAY - INTERVAL 0 HOUR, 'LOW', 'PENDING', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Onboarding call MediCore', 'Phone Call', 'CUSTOMER', 5, 6, 6, NOW() - INTERVAL 3 DAY - INTERVAL 0 HOUR, 'MEDIUM', 'COMPLETED', 'Demo task.', 'Discussed requirements; customer interested.', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Send welcome pack', 'Email', 'CUSTOMER', 3, 5, 5, NOW() - INTERVAL 8 DAY - INTERVAL 0 HOUR, 'LOW', 'COMPLETED', 'Demo task.', 'Discussed requirements; customer interested.', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW()),
  ('Old demo request', 'Product Demo', 'LEAD', 9, 6, 6, NOW() - INTERVAL 9 DAY - INTERVAL 0 HOUR, 'LOW', 'CANCELLED', 'Demo task.', NULL, NULL, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR, NOW());

INSERT INTO communications (related_entity_type, related_entity_id, communication_type, subject, notes, created_by_id, created_at) VALUES
  ('LEAD', 1, 'CALL', 'Intro call', 'Discussed requirements, shared pricing range.', 4, NOW() - INTERVAL 3 DAY - INTERVAL 0 HOUR),
  ('LEAD', 2, 'EMAIL', 'Brochure sent', 'Shared product brochure and case studies.', 5, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR),
  ('LEAD', 3, 'MEETING', 'Discovery meeting', '30-min discovery call completed.', 6, NOW() - INTERVAL 6 DAY - INTERVAL 0 HOUR),
  ('CUSTOMER', 1, 'NOTE', 'Renewal discussion', 'Customer open to a 2-year renewal.', 4, NOW() - INTERVAL 12 DAY - INTERVAL 0 HOUR),
  ('DEAL', 9, 'CALL', 'Pricing call', 'Customer asked for 5% discount on bundle.', 5, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR),
  ('DEAL', 13, 'MEETING', 'Contract walkthrough', 'Legal review in progress.', 6, NOW() - INTERVAL 1 DAY - INTERVAL 0 HOUR),
  ('DEAL', 10, 'EMAIL', 'Proposal shared', 'Sent revised proposal v2.', 4, NOW() - INTERVAL 3 DAY - INTERVAL 0 HOUR),
  ('DEAL', 14, 'DEMO', 'Analytics demo', 'Live demo delivered to 4 stakeholders.', 7, NOW() - INTERVAL 4 DAY - INTERVAL 0 HOUR),
  ('CUSTOMER', 2, 'CALL', 'Support check-in', 'No open issues.', 4, NOW() - INTERVAL 20 DAY - INTERVAL 0 HOUR),
  ('CUSTOMER', 5, 'NOTE', 'Go-live', 'Clinic suite went live on schedule.', 6, NOW() - INTERVAL 10 DAY - INTERVAL 0 HOUR);

INSERT INTO products (sku, name, description, category, unit_price, tax_rate, unit_of_measure, active, created_at, updated_at) VALUES
  ('SF-CRM-LIC', 'CRM License (per user / year)', 'Annual per-user CRM licence', 'Software', 12000, 18, 'user', 1, NOW(), NOW()),
  ('SF-ERP-STD', 'ERP Standard Suite', 'Core ERP modules with support', 'Software', 350000, 18, 'licence', 1, NOW(), NOW()),
  ('SF-IMPL', 'Implementation Service', 'Onboarding and configuration (per day)', 'Services', 15000, 18, 'day', 1, NOW(), NOW()),
  ('SF-TRAIN', 'Training Workshop', 'On-site team training (per day)', 'Services', 20000, 18, 'day', 1, NOW(), NOW()),
  ('SF-AMC', 'Annual Maintenance Contract', 'Support and updates for 12 months', 'Support', 60000, 18, 'year', 1, NOW(), NOW()),
  ('SF-POS', 'POS Integration Module', 'Point-of-sale connector', 'Software', 90000, 18, 'module', 1, NOW(), NOW()),
  ('SF-ANL', 'Analytics Dashboard Pack', 'Dashboards and reporting add-on', 'Software', 120000, 18, 'pack', 1, NOW(), NOW()),
  ('SF-OLD', 'Legacy Connector (retired)', 'No longer sold', 'Software', 30000, 18, 'module', 0, NOW(), NOW());

INSERT INTO quotations (id, quotation_number, version, customer_id, deal_id, created_by_id, issue_date, valid_until, status, subtotal, discount_total, tax_total, grand_total, terms, notes, sent_at, created_at, updated_at) VALUES
  (1, 'QT-2026-0001', 1, 2, 10, 4, CURDATE() - INTERVAL 3 DAY, CURDATE() + INTERVAL 27 DAY, 'DRAFT', 210000, 7500.0, 36450.0, 238950.0, 'Prices in INR. Payment within 15 days of invoice.', 'Demo quotation.', NULL, NOW() - INTERVAL 3 DAY, NOW()),
  (2, 'QT-2026-0002', 1, 2, 10, 4, CURDATE() - INTERVAL 3 DAY, CURDATE() + INTERVAL 27 DAY, 'SENT', 150000, 4500.0, 26190.0, 171690.0, 'Prices in INR. Payment within 15 days of invoice.', 'Demo quotation.', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 3 DAY, NOW()),
  (3, 'QT-2026-0003', 1, 10, 9, 5, CURDATE() - INTERVAL 3 DAY, CURDATE() + INTERVAL 27 DAY, 'SENT', 650000, 15000.0, 114300.0, 749300.0, 'Prices in INR. Payment within 15 days of invoice.', 'Demo quotation.', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 3 DAY, NOW()),
  (4, 'QT-2026-0004', 1, 7, 14, 7, CURDATE() - INTERVAL 3 DAY, CURDATE() + INTERVAL 27 DAY, 'ACCEPTED', 210000, 0.0, 37800.0, 247800.0, 'Prices in INR. Payment within 15 days of invoice.', 'Demo quotation.', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 3 DAY, NOW());

INSERT INTO quotation_items (quotation_id, product_id, sku_snapshot, name_snapshot, description_snapshot, quantity, unit_price_snapshot, discount_percent, tax_rate, line_total, line_position) VALUES
  (1, 3, 'SF-IMPL', 'Implementation Service', 'Onboarding and configuration (per day)', 10, 15000, 5, 18, 168150.0, 0),
  (1, 1, 'SF-CRM-LIC', 'CRM License (per user / year)', 'Annual per-user CRM licence', 5, 12000, 0, 18, 70800.0, 1),
  (2, 5, 'SF-AMC', 'Annual Maintenance Contract', 'Support and updates for 12 months', 1, 60000, 0, 18, 70800.0, 0),
  (2, 6, 'SF-POS', 'POS Integration Module', 'Point-of-sale connector', 1, 90000, 5, 18, 100890.0, 1),
  (3, 1, 'SF-CRM-LIC', 'CRM License (per user / year)', 'Annual per-user CRM licence', 25, 12000, 5, 18, 336300.0, 0),
  (3, 2, 'SF-ERP-STD', 'ERP Standard Suite', 'Core ERP modules with support', 1, 350000, 0, 18, 413000.0, 1),
  (4, 7, 'SF-ANL', 'Analytics Dashboard Pack', 'Dashboards and reporting add-on', 1, 120000, 0, 18, 141600.0, 0),
  (4, 3, 'SF-IMPL', 'Implementation Service', 'Onboarding and configuration (per day)', 6, 15000, 0, 18, 106200.0, 1);

INSERT INTO number_sequences (seq_name, next_val) VALUES ('QT-2026', 5) ON DUPLICATE KEY UPDATE next_val = 5;

INSERT INTO sales_targets (user_id, team_manager_id, period_type, period_start, period_end, target_amount, created_by_id, created_at) VALUES
  (4, NULL, 'MONTHLY', DATE_FORMAT(CURDATE(),'%Y-%m-01'), LAST_DAY(CURDATE()), 400000, 1, NOW()),
  (5, NULL, 'MONTHLY', DATE_FORMAT(CURDATE(),'%Y-%m-01'), LAST_DAY(CURDATE()), 350000, 1, NOW()),
  (6, NULL, 'MONTHLY', DATE_FORMAT(CURDATE(),'%Y-%m-01'), LAST_DAY(CURDATE()), 400000, 1, NOW()),
  (7, NULL, 'MONTHLY', DATE_FORMAT(CURDATE(),'%Y-%m-01'), LAST_DAY(CURDATE()), 300000, 1, NOW()),
  (NULL, 2, 'QUARTERLY', MAKEDATE(YEAR(CURDATE()),1) + INTERVAL (QUARTER(CURDATE())-1)*3 MONTH, LAST_DAY(MAKEDATE(YEAR(CURDATE()),1) + INTERVAL (QUARTER(CURDATE())*3-1) MONTH), 3000000, 1, NOW()),
  (NULL, 3, 'QUARTERLY', MAKEDATE(YEAR(CURDATE()),1) + INTERVAL (QUARTER(CURDATE())-1)*3 MONTH, LAST_DAY(MAKEDATE(YEAR(CURDATE()),1) + INTERVAL (QUARTER(CURDATE())*3-1) MONTH), 3200000, 1, NOW());

INSERT INTO notifications (user_id, title, message, related_entity_type, related_entity_id, is_read, dedup_key, created_at) VALUES
  (4, 'Lead assigned', 'Lead "Aditya Verma" was assigned to you.', 'LEAD', 1, 0, 'DEMO:1', NOW() - INTERVAL 1 DAY - INTERVAL 0 HOUR),
  (4, 'Task overdue', '"Send revised quotation" is overdue.', 'TASK', 8, 0, 'DEMO:2', NOW() - INTERVAL 0 DAY - INTERVAL 2 HOUR),
  (5, 'Follow-up soon', '"Negotiation call - Gupta" is due soon.', 'TASK', 7, 0, 'DEMO:3', NOW() - INTERVAL 0 DAY - INTERVAL 1 HOUR),
  (2, 'Inactive deal', 'Deal "Hotel booking module" has had no activity.', 'DEAL', 12, 0, 'DEMO:4', NOW() - INTERVAL 0 DAY - INTERVAL 5 HOUR),
  (1, 'Welcome', 'SalesFlow demo data has been loaded.', NULL, NULL, 1, 'DEMO:5', NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR);

INSERT INTO audit_logs (actor_id, action, entity_type, entity_id, summary, details, created_at) VALUES
  (1, 'USER_CREATE', 'USER', 2, 'Created user manager1', NULL, NOW() - INTERVAL 30 DAY - INTERVAL 0 HOUR),
  (2, 'LEAD_ASSIGN', 'LEAD', 1, 'Assigned lead to exec1', NULL, NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR),
  (4, 'DEAL_STAGE', 'DEAL', 9, 'Moved deal to Negotiation', 'Proposal / Quotation -> Negotiation', NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR),
  (5, 'QUOTATION_STATUS', 'QUOTATION', 2, 'Quotation marked Sent', 'DRAFT -> SENT', NOW() - INTERVAL 2 DAY - INTERVAL 0 HOUR);

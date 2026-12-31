import React, { useState } from 'react';
import {
  WealthConstants,
  type CashTransaction,
  type DocumentRecord,
  type FamilyMember,
  type FixedDeposit,
  type InvestmentRecord,
  type LiabilityRecord,
  type OtherAssetRecord,
  type PropertyRecord,
  type ReminderRecord,
  type SipPlan,
} from '../types/wealth';
import { labelize, todayIso } from '../lib/formatters';
import { Field, Modal, btnPrimary, btnSecondary, inputCls } from '../components/Ui';

export function PropertyModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: PropertyRecord | null;
  onSave: (record: Omit<PropertyRecord, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState(initial?.name || '');
  const [propertyType, setPropertyType] = useState(initial?.propertyType || 'APARTMENT');
  const [city, setCity] = useState(initial?.city || '');
  const [address, setAddress] = useState(initial?.address || '');
  const [purchaseDate, setPurchaseDate] = useState(initial?.purchaseDate || todayIso());
  const [purchasePrice, setPurchasePrice] = useState(String(initial?.purchasePrice ?? ''));
  const [currentValue, setCurrentValue] = useState(String(initial?.currentValue ?? ''));
  const [ownershipType, setOwnershipType] = useState(initial?.ownershipType || 'SOLE');
  const [ownershipPct, setOwnershipPct] = useState(String(initial?.ownershipPct ?? '100'));
  const [area, setArea] = useState(String(initial?.area ?? '0'));
  const [areaUnit, setAreaUnit] = useState(initial?.areaUnit || 'SQFT');
  const [registrationCharges, setRegistrationCharges] = useState(String(initial?.registrationCharges ?? '0'));
  const [additionalCosts, setAdditionalCosts] = useState(String(initial?.additionalCosts ?? '0'));
  const [outstandingLoanAmount, setOutstandingLoanAmount] = useState(String(initial?.outstandingLoanAmount ?? '0'));
  const [monthlyRentalIncome, setMonthlyRentalIncome] = useState(String(initial?.monthlyRentalIncome ?? '0'));
  const [annualMaintenance, setAnnualMaintenance] = useState(String(initial?.annualMaintenance ?? '0'));
  const [notes, setNotes] = useState(initial?.notes || '');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !city.trim()) return;
    setBusy(true);
    try {
      await onSave(
        {
          name: name.trim(),
          propertyType: propertyType as PropertyRecord['propertyType'],
          city: city.trim(),
          address: address.trim(),
          purchaseDate,
          purchasePrice: Math.max(0, Number(purchasePrice) || 0),
          currentValue: Math.max(0, Number(currentValue) || 0),
          ownershipType: ownershipType as PropertyRecord['ownershipType'],
          ownershipPct: Math.min(100, Math.max(1, Number(ownershipPct) || 100)),
          area: Math.max(0, Number(area) || 0),
          areaUnit: areaUnit as PropertyRecord['areaUnit'],
          registrationCharges: Math.max(0, Number(registrationCharges) || 0),
          additionalCosts: Math.max(0, Number(additionalCosts) || 0),
          outstandingLoanAmount: Math.max(0, Number(outstandingLoanAmount) || 0),
          monthlyRentalIncome: Math.max(0, Number(monthlyRentalIncome) || 0),
          annualMaintenance: Math.max(0, Number(annualMaintenance) || 0),
          notes: notes.trim(),
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Property' : 'Add Property'} onClose={onClose} maxWidth="max-w-2xl">
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Property Name" required>
          <input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} required placeholder="e.g. Baner Apartment" />
        </Field>
        <Field label="City" required>
          <input className={inputCls} value={city} onChange={(e) => setCity(e.target.value)} required placeholder="e.g. Pune" />
        </Field>
        <Field label="Property Type">
          <select className={inputCls} value={propertyType} onChange={(e) => setPropertyType(e.target.value as PropertyRecord['propertyType'])}>
            {WealthConstants.propertyTypes.map((t) => <option key={t} value={t}>{labelize(t)}</option>)}
          </select>
        </Field>
        <Field label="Purchase Date" required>
          <input type="date" className={inputCls} value={purchaseDate} onChange={(e) => setPurchaseDate(e.target.value)} required />
        </Field>
        <Field label="Purchase Price">
          <input type="number" min="0" step="0.01" className={inputCls} value={purchasePrice} onChange={(e) => setPurchasePrice(e.target.value)} />
        </Field>
        <Field label="Current Market Value">
          <input type="number" min="0" step="0.01" className={inputCls} value={currentValue} onChange={(e) => setCurrentValue(e.target.value)} />
        </Field>
        <Field label="Ownership Type">
          <select className={inputCls} value={ownershipType} onChange={(e) => setOwnershipType(e.target.value as PropertyRecord['ownershipType'])}>
            {WealthConstants.ownershipTypes.map((t) => <option key={t} value={t}>{labelize(t)}</option>)}
          </select>
        </Field>
        <Field label="Ownership %">
          <input type="number" min="1" max="100" className={inputCls} value={ownershipPct} onChange={(e) => setOwnershipPct(e.target.value)} />
        </Field>
        <Field label="Area">
          <input type="number" min="0" className={inputCls} value={area} onChange={(e) => setArea(e.target.value)} />
        </Field>
        <Field label="Area Unit">
          <select className={inputCls} value={areaUnit} onChange={(e) => setAreaUnit(e.target.value as PropertyRecord['areaUnit'])}>
            {WealthConstants.areaUnits.map((t) => <option key={t} value={t}>{t}</option>)}
          </select>
        </Field>
        <Field label="Registration Charges">
          <input type="number" min="0" className={inputCls} value={registrationCharges} onChange={(e) => setRegistrationCharges(e.target.value)} />
        </Field>
        <Field label="Additional Costs (Interiors/Stamp)">
          <input type="number" min="0" className={inputCls} value={additionalCosts} onChange={(e) => setAdditionalCosts(e.target.value)} />
        </Field>
        <Field label="Linked Outstanding Loan">
          <input type="number" min="0" className={inputCls} value={outstandingLoanAmount} onChange={(e) => setOutstandingLoanAmount(e.target.value)} />
        </Field>
        <Field label="Monthly Rental Income">
          <input type="number" min="0" className={inputCls} value={monthlyRentalIncome} onChange={(e) => setMonthlyRentalIncome(e.target.value)} />
        </Field>
        <Field label="Annual Maintenance">
          <input type="number" min="0" className={inputCls} value={annualMaintenance} onChange={(e) => setAnnualMaintenance(e.target.value)} />
        </Field>
        <Field label="Address">
          <input className={inputCls} value={address} onChange={(e) => setAddress(e.target.value)} />
        </Field>
        <div className="sm:col-span-2">
          <Field label="Notes">
            <textarea rows={2} className={inputCls} value={notes} onChange={(e) => setNotes(e.target.value)} />
          </Field>
        </div>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Property'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function FixedDepositModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: FixedDeposit | null;
  onSave: (record: Omit<FixedDeposit, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [bankName, setBankName] = useState(initial?.bankName || '');
  const [referenceNo, setReferenceNo] = useState(initial?.referenceNo || '');
  const [principal, setPrincipal] = useState(String(initial?.principal ?? ''));
  const [interestRate, setInterestRate] = useState(String(initial?.interestRate ?? ''));
  const [startDate, setStartDate] = useState(initial?.startDate || todayIso());
  const [maturityDate, setMaturityDate] = useState(initial?.maturityDate || todayIso());
  const [durationMonths, setDurationMonths] = useState(String(initial?.durationMonths ?? '12'));
  const [fdType, setFdType] = useState(initial?.fdType || 'CUMULATIVE');
  const [compoundingFreq, setCompoundingFreq] = useState(initial?.compoundingFreq || 'QUARTERLY');
  const [payoutFreq, setPayoutFreq] = useState(initial?.payoutFreq || 'ON_MATURITY');
  const [confirmedMaturity, setConfirmedMaturity] = useState(initial?.confirmedMaturity != null ? String(initial.confirmedMaturity) : '');
  const [nominee, setNominee] = useState(initial?.nominee || '');
  const [status, setStatus] = useState(initial?.status || 'ACTIVE');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!bankName.trim() || !referenceNo.trim()) return;
    setBusy(true);
    try {
      await onSave(
        {
          bankName: bankName.trim(),
          referenceNo: referenceNo.trim(),
          principal: Math.max(0, Number(principal) || 0),
          interestRate: Math.min(50, Math.max(0, Number(interestRate) || 0)),
          startDate,
          maturityDate,
          durationMonths: Math.max(0, Math.round(Number(durationMonths) || 0)),
          fdType: fdType as FixedDeposit['fdType'],
          compoundingFreq: compoundingFreq as FixedDeposit['compoundingFreq'],
          payoutFreq: payoutFreq as FixedDeposit['payoutFreq'],
          confirmedMaturity: confirmedMaturity ? Number(confirmedMaturity) : null,
          nominee: nominee.trim(),
          status: status as FixedDeposit['status'],
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Fixed Deposit' : 'Add Fixed Deposit'} onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Bank Name" required>
          <input className={inputCls} value={bankName} onChange={(e) => setBankName(e.target.value)} required />
        </Field>
        <Field label="FD Reference No." required>
          <input className={inputCls} value={referenceNo} onChange={(e) => setReferenceNo(e.target.value)} required />
        </Field>
        <Field label="Principal Amount" required>
          <input type="number" min="0" step="0.01" className={inputCls} value={principal} onChange={(e) => setPrincipal(e.target.value)} required />
        </Field>
        <Field label="Interest Rate (% p.a.)" required>
          <input type="number" min="0" max="50" step="0.01" className={inputCls} value={interestRate} onChange={(e) => setInterestRate(e.target.value)} required />
        </Field>
        <Field label="Start Date" required>
          <input type="date" className={inputCls} value={startDate} onChange={(e) => setStartDate(e.target.value)} required />
        </Field>
        <Field label="Maturity Date" required>
          <input type="date" className={inputCls} value={maturityDate} onChange={(e) => setMaturityDate(e.target.value)} required />
        </Field>
        <Field label="Duration (Months)">
          <input type="number" min="0" max="600" className={inputCls} value={durationMonths} onChange={(e) => setDurationMonths(e.target.value)} />
        </Field>
        <Field label="FD Type">
          <select className={inputCls} value={fdType} onChange={(e) => setFdType(e.target.value as FixedDeposit['fdType'])}>
            {WealthConstants.fdTypes.map((t) => <option key={t} value={t}>{labelize(t)}</option>)}
          </select>
        </Field>
        <Field label="Compounding">
          <select className={inputCls} value={compoundingFreq} onChange={(e) => setCompoundingFreq(e.target.value as FixedDeposit['compoundingFreq'])}>
            {WealthConstants.compoundingFreqs.map((t) => <option key={t} value={t}>{labelize(t)}</option>)}
          </select>
        </Field>
        <Field label="Payout Frequency">
          <select className={inputCls} value={payoutFreq} onChange={(e) => setPayoutFreq(e.target.value as FixedDeposit['payoutFreq'])}>
            {WealthConstants.payoutFreqs.map((t) => <option key={t} value={t}>{labelize(t)}</option>)}
          </select>
        </Field>
        <Field label="Bank-Confirmed Maturity (Optional)">
          <input type="number" min="0" step="0.01" className={inputCls} value={confirmedMaturity} onChange={(e) => setConfirmedMaturity(e.target.value)} />
        </Field>
        <Field label="Nominee">
          <input className={inputCls} value={nominee} onChange={(e) => setNominee(e.target.value)} />
        </Field>
        <Field label="Status">
          <select className={inputCls} value={status} onChange={(e) => setStatus(e.target.value as FixedDeposit['status'])}>
            {WealthConstants.fdStatuses.map((t) => <option key={t} value={t}>{labelize(t)}</option>)}
          </select>
        </Field>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save FD'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function InvestmentModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: InvestmentRecord | null;
  onSave: (record: Omit<InvestmentRecord, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState(initial?.name || '');
  const [category, setCategory] = useState<string>(initial?.category || 'MUTUAL_FUND');
  const [provider, setProvider] = useState(initial?.provider || '');
  const [investmentDate, setInvestmentDate] = useState(initial?.investmentDate || todayIso());
  const [investedAmount, setInvestedAmount] = useState(String(initial?.investedAmount ?? ''));
  const [currentValue, setCurrentValue] = useState(String(initial?.currentValue ?? ''));
  const [units, setUnits] = useState(String(initial?.units ?? '0'));
  const [status, setStatus] = useState(initial?.status || 'ACTIVE');
  const [tickerSymbol, setTickerSymbol] = useState(initial?.tickerSymbol || '');
  const [exchange, setExchange] = useState(initial?.exchange || '');
  const [folioNumber, setFolioNumber] = useState(initial?.folioNumber || '');
  const [nominee, setNominee] = useState(initial?.nominee || '');
  const [notes, setNotes] = useState(initial?.notes || '');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !provider.trim()) return;
    setBusy(true);
    try {
      await onSave(
        {
          name: name.trim(),
          category: category as InvestmentRecord['category'],
          provider: provider.trim(),
          investmentDate,
          investedAmount: Math.max(0, Number(investedAmount) || 0),
          units: Math.max(0, Number(units) || 0),
          currentValue: Math.max(0, Number(currentValue) || 0),
          status: status as InvestmentRecord['status'],
          tickerSymbol: tickerSymbol.trim(),
          exchange: exchange.trim(),
          folioNumber: folioNumber.trim(),
          nominee: nominee.trim(),
          notes: notes.trim(),
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Investment' : 'Add Investment'} onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Investment Name" required>
          <input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} required placeholder="e.g. Nifty 50 Index Fund" />
        </Field>
        <Field label="Category">
          <select className={inputCls} value={category} onChange={(e) => setCategory(e.target.value)}>
            {WealthConstants.investmentCategories.map((c) => <option key={c} value={c}>{labelize(c)}</option>)}
          </select>
        </Field>
        <Field label="Provider / Broker / AMC" required>
          <input className={inputCls} value={provider} onChange={(e) => setProvider(e.target.value)} required />
        </Field>
        <Field label="Investment Date" required>
          <input type="date" className={inputCls} value={investmentDate} onChange={(e) => setInvestmentDate(e.target.value)} required />
        </Field>
        <Field label="Invested Amount" required>
          <input type="number" min="0" step="0.01" className={inputCls} value={investedAmount} onChange={(e) => setInvestedAmount(e.target.value)} required />
        </Field>
        <Field label="Current Value" required>
          <input type="number" min="0" step="0.01" className={inputCls} value={currentValue} onChange={(e) => setCurrentValue(e.target.value)} required />
        </Field>
        <Field label="Units / Shares">
          <input type="number" min="0" step="0.0001" className={inputCls} value={units} onChange={(e) => setUnits(e.target.value)} />
        </Field>
        <Field label="Status">
          <select className={inputCls} value={status} onChange={(e) => setStatus(e.target.value as InvestmentRecord['status'])}>
            {WealthConstants.investmentStatuses.map((s) => <option key={s} value={s}>{labelize(s)}</option>)}
          </select>
        </Field>
        {category === 'STOCK' ? (
          <>
            <Field label="Ticker Symbol">
              <input className={inputCls} value={tickerSymbol} onChange={(e) => setTickerSymbol(e.target.value)} placeholder="e.g. RELIANCE" />
            </Field>
            <Field label="Exchange">
              <input className={inputCls} value={exchange} onChange={(e) => setExchange(e.target.value)} placeholder="NSE / BSE" />
            </Field>
          </>
        ) : (
          <Field label="Folio / Account No. (optional)">
            <input className={inputCls} value={folioNumber} onChange={(e) => setFolioNumber(e.target.value)} />
          </Field>
        )}
        <Field label="Nominee">
          <input className={inputCls} value={nominee} onChange={(e) => setNominee(e.target.value)} />
        </Field>
        <div className="sm:col-span-2">
          <Field label="Notes">
            <textarea rows={2} className={inputCls} value={notes} onChange={(e) => setNotes(e.target.value)} />
          </Field>
        </div>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Investment'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function SipModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: SipPlan | null;
  onSave: (record: Omit<SipPlan, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState(initial?.name || '');
  const [fundName, setFundName] = useState(initial?.fundName || '');
  const [provider, setProvider] = useState(initial?.provider || '');
  const [schemeCategory, setSchemeCategory] = useState(initial?.schemeCategory || '');
  const [folioNumber, setFolioNumber] = useState(initial?.folioNumber || '');
  const [monthlyAmount, setMonthlyAmount] = useState(String(initial?.monthlyAmount ?? ''));
  const [frequency, setFrequency] = useState(initial?.frequency || 'MONTHLY');
  const [startDate, setStartDate] = useState(initial?.startDate || todayIso());
  const [installmentDay, setInstallmentDay] = useState(String(initial?.installmentDay ?? '10'));
  const [endDate, setEndDate] = useState(initial?.endDate || '');
  const [totalInstallments, setTotalInstallments] = useState(String(initial?.totalInstallments ?? '0'));
  const [currentValue, setCurrentValue] = useState(String(initial?.currentValue ?? '0'));
  const [status, setStatus] = useState<string>(initial?.status || 'ACTIVE');
  const [nominee, setNominee] = useState(initial?.nominee || '');
  const [notes, setNotes] = useState(initial?.notes || '');
  const [busy, setBusy] = useState(false);

  const statusOpts = WealthConstants.sipPlanStatuses.includes(status as (typeof WealthConstants.sipPlanStatuses)[number])
    ? [...WealthConstants.sipPlanStatuses]
    : [status, ...WealthConstants.sipPlanStatuses];

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || Number(monthlyAmount) <= 0) return;
    setBusy(true);
    try {
      await onSave(
        {
          name: name.trim(),
          fundName: fundName.trim(),
          provider: provider.trim(),
          schemeCategory: schemeCategory.trim(),
          folioNumber: folioNumber.trim(),
          monthlyAmount: Math.max(1, Number(monthlyAmount)),
          startMonth: startDate.slice(0, 7),
          startDate,
          installmentDay: Math.min(31, Math.max(1, Math.round(Number(installmentDay) || 10))),
          frequency: frequency as SipPlan['frequency'],
          endDate: endDate || '',
          totalInstallments: Math.max(0, Math.round(Number(totalInstallments) || 0)),
          currentValue: Math.max(0, Number(currentValue) || 0),
          status,
          nominee: nominee.trim(),
          notes: notes.trim(),
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit SIP Plan' : 'Add SIP Plan'} subtitle="Installments are never auto-marked PAID" onClose={onClose} maxWidth="max-w-2xl">
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="SIP Name" required>
          <input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} required placeholder="e.g. Core Index SIP" />
        </Field>
        <Field label="Mutual Fund Name">
          <input className={inputCls} value={fundName} onChange={(e) => setFundName(e.target.value)} placeholder="e.g. UTI Nifty 50 Index Direct" />
        </Field>
        <Field label="AMC / Fund House">
          <input className={inputCls} value={provider} onChange={(e) => setProvider(e.target.value)} />
        </Field>
        <Field label="Scheme Category">
          <input className={inputCls} value={schemeCategory} onChange={(e) => setSchemeCategory(e.target.value)} placeholder="Index / Flexi Cap / ELSS" />
        </Field>
        <Field label="SIP Amount" required>
          <input type="number" min="1" step="0.01" className={inputCls} value={monthlyAmount} onChange={(e) => setMonthlyAmount(e.target.value)} required />
        </Field>
        <Field label="Frequency">
          <select className={inputCls} value={frequency} onChange={(e) => setFrequency(e.target.value as SipPlan['frequency'])}>
            {WealthConstants.sipFrequencies.map((f) => <option key={f} value={f}>{labelize(f)}</option>)}
          </select>
        </Field>
        <Field label="Start Date" required>
          <input type="date" className={inputCls} value={startDate} onChange={(e) => setStartDate(e.target.value)} required />
        </Field>
        <Field label="Installment Day (1–31)">
          <input type="number" min="1" max="31" className={inputCls} value={installmentDay} onChange={(e) => setInstallmentDay(e.target.value)} />
        </Field>
        <Field label="End Date (optional)">
          <input type="date" className={inputCls} value={endDate} onChange={(e) => setEndDate(e.target.value)} />
        </Field>
        <Field label="Total Installments (0 = ongoing)">
          <input type="number" min="0" className={inputCls} value={totalInstallments} onChange={(e) => setTotalInstallments(e.target.value)} />
        </Field>
        <Field label="Current Portfolio Value">
          <input type="number" min="0" step="0.01" className={inputCls} value={currentValue} onChange={(e) => setCurrentValue(e.target.value)} />
        </Field>
        <Field label="Plan Status">
          <select className={inputCls} value={status} onChange={(e) => setStatus(e.target.value)}>
            {statusOpts.map((s) => <option key={s} value={s}>{labelize(s)}</option>)}
          </select>
        </Field>
        <Field label="Folio Number (optional)">
          <input className={inputCls} value={folioNumber} onChange={(e) => setFolioNumber(e.target.value)} />
        </Field>
        <Field label="Nominee (optional)">
          <input className={inputCls} value={nominee} onChange={(e) => setNominee(e.target.value)} />
        </Field>
        <div className="sm:col-span-2">
          <Field label="Notes">
            <textarea rows={2} className={inputCls} value={notes} onChange={(e) => setNotes(e.target.value)} />
          </Field>
        </div>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save SIP Plan'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function LiabilityModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: LiabilityRecord | null;
  onSave: (record: Omit<LiabilityRecord, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState(initial?.name || '');
  const [category, setCategory] = useState(initial?.category || 'HOME_LOAN');
  const [lender, setLender] = useState(initial?.lender || '');
  const [originalAmount, setOriginalAmount] = useState(String(initial?.originalAmount ?? ''));
  const [outstandingAmount, setOutstandingAmount] = useState(String(initial?.outstandingAmount ?? ''));
  const [interestRate, setInterestRate] = useState(String(initial?.interestRate ?? ''));
  const [emiAmount, setEmiAmount] = useState(String(initial?.emiAmount ?? ''));
  const [startDate, setStartDate] = useState(initial?.startDate || todayIso());
  const [nextEmiDate, setNextEmiDate] = useState(initial?.nextEmiDate || todayIso());
  const [paymentFreq, setPaymentFreq] = useState(initial?.paymentFreq || 'MONTHLY');
  const [status, setStatus] = useState(initial?.status || 'ACTIVE');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !lender.trim()) return;
    setBusy(true);
    try {
      await onSave(
        {
          name: name.trim(),
          category: category as LiabilityRecord['category'],
          lender: lender.trim(),
          originalAmount: Math.max(0, Number(originalAmount) || 0),
          outstandingAmount: Math.max(0, Number(outstandingAmount) || 0),
          interestRate: Math.min(100, Math.max(0, Number(interestRate) || 0)),
          emiAmount: Math.max(0, Number(emiAmount) || 0),
          startDate,
          nextEmiDate,
          paymentFreq: paymentFreq as LiabilityRecord['paymentFreq'],
          status: status as LiabilityRecord['status'],
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Loan / Liability' : 'Add Loan / Liability'} onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Loan Name" required>
          <input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} required />
        </Field>
        <Field label="Lender" required>
          <input className={inputCls} value={lender} onChange={(e) => setLender(e.target.value)} required />
        </Field>
        <Field label="Category">
          <select className={inputCls} value={category} onChange={(e) => setCategory(e.target.value as LiabilityRecord['category'])}>
            {WealthConstants.loanCategories.map((c) => <option key={c} value={c}>{labelize(c)}</option>)}
          </select>
        </Field>
        <Field label="Status">
          <select className={inputCls} value={status} onChange={(e) => setStatus(e.target.value as LiabilityRecord['status'])}>
            <option value="ACTIVE">Active</option>
            <option value="CLOSED">Closed</option>
          </select>
        </Field>
        <Field label="Original Amount">
          <input type="number" min="0" step="0.01" className={inputCls} value={originalAmount} onChange={(e) => setOriginalAmount(e.target.value)} />
        </Field>
        <Field label="Outstanding Amount" required>
          <input type="number" min="0" step="0.01" className={inputCls} value={outstandingAmount} onChange={(e) => setOutstandingAmount(e.target.value)} required />
        </Field>
        <Field label="Interest Rate (%)">
          <input type="number" min="0" max="100" step="0.01" className={inputCls} value={interestRate} onChange={(e) => setInterestRate(e.target.value)} />
        </Field>
        <Field label="EMI Amount">
          <input type="number" min="0" step="0.01" className={inputCls} value={emiAmount} onChange={(e) => setEmiAmount(e.target.value)} />
        </Field>
        <Field label="Start Date">
          <input type="date" className={inputCls} value={startDate} onChange={(e) => setStartDate(e.target.value)} />
        </Field>
        <Field label="Next EMI Date">
          <input type="date" className={inputCls} value={nextEmiDate} onChange={(e) => setNextEmiDate(e.target.value)} />
        </Field>
        <Field label="Payment Frequency">
          <select className={inputCls} value={paymentFreq} onChange={(e) => setPaymentFreq(e.target.value as LiabilityRecord['paymentFreq'])}>
            {WealthConstants.paymentFreqs.map((f) => <option key={f} value={f}>{labelize(f)}</option>)}
          </select>
        </Field>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Loan'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function TransactionModal({
  open,
  defaultType = 'EXPENSE',
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  defaultType?: 'INCOME' | 'EXPENSE' | 'TRANSFER';
  initial?: CashTransaction | null;
  onSave: (record: Omit<CashTransaction, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [txnType, setTxnType] = useState<'INCOME' | 'EXPENSE' | 'TRANSFER'>(initial?.txnType || defaultType);
  const categories =
    txnType === 'INCOME'
      ? WealthConstants.incomeCategories
      : txnType === 'TRANSFER'
        ? WealthConstants.transferCategories
        : WealthConstants.expenseCategories;
  const [category, setCategory] = useState(initial?.category || categories[0]);
  const [amount, setAmount] = useState(String(initial?.amount ?? ''));
  const [txnDate, setTxnDate] = useState(initial?.txnDate || todayIso());
  const [paymentMethod, setPaymentMethod] = useState(initial?.paymentMethod || 'UPI');
  const [status, setStatus] = useState<'ACTUAL' | 'EXPECTED'>(initial?.status || 'ACTUAL');
  const [description, setDescription] = useState(initial?.description || '');
  const [recurring, setRecurring] = useState(initial?.recurring || false);
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (Number(amount) <= 0) return;
    setBusy(true);
    try {
      await onSave(
        {
          txnType,
          category,
          amount: Number(amount),
          txnDate,
          paymentMethod,
          status,
          description: description.trim(),
          recurring,
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Transaction' : `Add ${labelize(txnType)}`} onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Type">
          <select
            className={inputCls}
            value={txnType}
            onChange={(e) => {
              const t = e.target.value as 'INCOME' | 'EXPENSE' | 'TRANSFER';
              setTxnType(t);
              setCategory(
                t === 'INCOME'
                  ? WealthConstants.incomeCategories[0]
                  : t === 'TRANSFER'
                    ? WealthConstants.transferCategories[0]
                    : WealthConstants.expenseCategories[0]
              );
            }}
          >
            <option value="INCOME">Income</option>
            <option value="EXPENSE">Expense</option>
            <option value="TRANSFER">Transfer (Excluded from Income/Expense)</option>
          </select>
        </Field>
        <Field label="Category">
          <select className={inputCls} value={category} onChange={(e) => setCategory(e.target.value)}>
            {categories.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
        </Field>
        <Field label="Amount" required>
          <input type="number" min="0.01" step="0.01" className={inputCls} value={amount} onChange={(e) => setAmount(e.target.value)} required />
        </Field>
        <Field label="Date" required>
          <input type="date" className={inputCls} value={txnDate} onChange={(e) => setTxnDate(e.target.value)} required />
        </Field>
        <Field label="Payment Method">
          <select className={inputCls} value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
            {WealthConstants.paymentMethods.map((m) => <option key={m} value={m}>{m}</option>)}
          </select>
        </Field>
        <Field label="Status">
          <select className={inputCls} value={status} onChange={(e) => setStatus(e.target.value as 'ACTUAL' | 'EXPECTED')}>
            <option value="ACTUAL">Actual (Confirmed)</option>
            <option value="EXPECTED">Expected (Planned)</option>
          </select>
        </Field>
        <div className="sm:col-span-2">
          <Field label="Description">
            <input className={inputCls} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Short note" />
          </Field>
        </div>
        <label className="flex items-center gap-2 text-xs text-slate-600 dark:text-slate-300 sm:col-span-2">
          <input type="checkbox" checked={recurring} onChange={(e) => setRecurring(e.target.checked)} className="rounded" />
          Recurring monthly/periodic entry
        </label>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Transaction'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function OtherAssetModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: OtherAssetRecord | null;
  onSave: (record: Omit<OtherAssetRecord, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState(initial?.name || '');
  const [category, setCategory] = useState(initial?.category || 'VEHICLE');
  const [purchaseValue, setPurchaseValue] = useState(String(initial?.purchaseValue ?? ''));
  const [currentValue, setCurrentValue] = useState(String(initial?.currentValue ?? ''));
  const [purchaseDate, setPurchaseDate] = useState(initial?.purchaseDate || todayIso());
  const [notes, setNotes] = useState(initial?.notes || '');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    setBusy(true);
    try {
      await onSave(
        {
          name: name.trim(),
          category,
          purchaseDate,
          purchaseValue: Math.max(0, Number(purchaseValue) || 0),
          currentValue: Math.max(0, Number(currentValue) || 0),
          notes: notes.trim(),
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Other Asset' : 'Add Other Asset'} onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Asset Name" required><input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} required /></Field>
        <Field label="Category">
          <select className={inputCls} value={category} onChange={(e) => setCategory(e.target.value)}>
            {WealthConstants.otherAssetCategories.map((c) => <option key={c} value={c}>{labelize(c)}</option>)}
          </select>
        </Field>
        <Field label="Purchase Value"><input type="number" min="0" className={inputCls} value={purchaseValue} onChange={(e) => setPurchaseValue(e.target.value)} /></Field>
        <Field label="Current Value" required><input type="number" min="0" className={inputCls} value={currentValue} onChange={(e) => setCurrentValue(e.target.value)} required /></Field>
        <Field label="Purchase Date"><input type="date" className={inputCls} value={purchaseDate} onChange={(e) => setPurchaseDate(e.target.value)} /></Field>
        <div className="sm:col-span-2"><Field label="Notes"><textarea rows={2} className={inputCls} value={notes} onChange={(e) => setNotes(e.target.value)} /></Field></div>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Asset'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function ReminderModal({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: ReminderRecord | null;
  onSave: (record: Omit<ReminderRecord, 'id' | 'userId'>, id?: string) => Promise<void>;
  onClose: () => void;
}) {
  const [title, setTitle] = useState(initial?.title || '');
  const [category, setCategory] = useState(initial?.category || 'CUSTOM');
  const [dueDate, setDueDate] = useState(initial?.dueDate || todayIso());
  const [advanceDays, setAdvanceDays] = useState(String(initial?.advanceDays ?? '7'));
  const [recurringFreq, setRecurringFreq] = useState(initial?.recurringFreq || 'NONE');
  const [amount, setAmount] = useState(initial?.amount != null ? String(initial.amount) : '');
  const [notes, setNotes] = useState(initial?.notes || '');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    setBusy(true);
    try {
      await onSave(
        {
          title: title.trim(),
          category,
          dueDate,
          advanceDays: Math.max(0, Math.round(Number(advanceDays) || 7)),
          recurringFreq,
          amount: amount ? Number(amount) : null,
          completed: initial?.completed || false,
          sourceKey: initial?.sourceKey || '',
          notes: notes.trim(),
        },
        initial?.id
      );
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title={initial ? 'Edit Reminder' : 'Add Reminder'} onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Title" required><input className={inputCls} value={title} onChange={(e) => setTitle(e.target.value)} required /></Field>
        <Field label="Category">
          <select className={inputCls} value={category} onChange={(e) => setCategory(e.target.value)}>
            {WealthConstants.reminderCategories.map((c) => <option key={c} value={c}>{labelize(c)}</option>)}
          </select>
        </Field>
        <Field label="Due Date" required><input type="date" className={inputCls} value={dueDate} onChange={(e) => setDueDate(e.target.value)} required /></Field>
        <Field label="Advance Notice (Days)"><input type="number" min="0" max="365" className={inputCls} value={advanceDays} onChange={(e) => setAdvanceDays(e.target.value)} /></Field>
        <Field label="Recurring">
          <select className={inputCls} value={recurringFreq} onChange={(e) => setRecurringFreq(e.target.value)}>
            {WealthConstants.recurringFreqs.map((f) => <option key={f} value={f}>{labelize(f)}</option>)}
          </select>
        </Field>
        <Field label="Expected Amount (Optional)"><input type="number" min="0" step="0.01" className={inputCls} value={amount} onChange={(e) => setAmount(e.target.value)} /></Field>
        <div className="sm:col-span-2"><Field label="Notes"><textarea rows={2} className={inputCls} value={notes} onChange={(e) => setNotes(e.target.value)} /></Field></div>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Reminder'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function DocumentModal({
  open,
  onSave,
  onClose,
}: {
  open: boolean;
  onSave: (record: Omit<DocumentRecord, 'id' | 'userId'>) => Promise<void>;
  onClose: () => void;
}) {
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('OTHER');
  const [linkedType, setLinkedType] = useState('NONE');
  const [linkedName, setLinkedName] = useState('');
  const [fileName, setFileName] = useState('');
  const [mimeType, setMimeType] = useState('application/pdf');
  const [fileSizeBytes, setFileSizeBytes] = useState(0);
  const [description, setDescription] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !fileName.trim()) return;
    setBusy(true);
    try {
      await onSave({
        title: title.trim(),
        category,
        linkedType,
        linkedName: linkedName.trim(),
        fileName: fileName.trim().slice(0, 180),
        mimeType,
        fileSizeBytes: Math.min(52_428_800, Math.max(0, fileSizeBytes)),
        uploadDate: todayIso(),
        description: description.trim(),
      });
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title="Add Document Metadata" subtitle="Files stay safely on your device; metadata syncs across Android & Web" onClose={onClose}>
      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Field label="Document Title" required><input className={inputCls} value={title} onChange={(e) => setTitle(e.target.value)} required /></Field>
        <Field label="Category">
          <select className={inputCls} value={category} onChange={(e) => setCategory(e.target.value)}>
            {WealthConstants.docCategories.map((c) => <option key={c} value={c}>{labelize(c)}</option>)}
          </select>
        </Field>
        <Field label="Pick File for Metadata (optional)">
          <input
            type="file"
            accept="application/pdf,image/*,text/plain,text/csv"
            className={`${inputCls} text-xs`}
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) {
                setFileName(f.name);
                setMimeType(f.type || 'application/pdf');
                setFileSizeBytes(f.size);
              }
            }}
          />
        </Field>
        <Field label="File Name" required><input className={inputCls} value={fileName} onChange={(e) => setFileName(e.target.value)} required placeholder="sale_deed.pdf" /></Field>
        <Field label="Linked Asset Type">
          <select className={inputCls} value={linkedType} onChange={(e) => setLinkedType(e.target.value)}>
            {WealthConstants.docLinkedTypes.map((c) => <option key={c} value={c}>{labelize(c)}</option>)}
          </select>
        </Field>
        <Field label="Linked Asset Name"><input className={inputCls} value={linkedName} onChange={(e) => setLinkedName(e.target.value)} /></Field>
        <div className="sm:col-span-2"><Field label="Notes"><textarea rows={2} className={inputCls} value={description} onChange={(e) => setDescription(e.target.value)} /></Field></div>
        <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Metadata'}</button>
        </div>
      </form>
    </Modal>
  );
}

export function FamilyMemberModal({
  open,
  onSave,
  onClose,
}: {
  open: boolean;
  onSave: (record: Omit<FamilyMember, 'id' | 'userId'>) => Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState('');
  const [relationship, setRelationship] = useState('Spouse');
  const [email, setEmail] = useState('');
  const [canViewAssets, setCanViewAssets] = useState(true);
  const [canViewLiabilities, setCanViewLiabilities] = useState(false);
  const [canViewDocuments, setCanViewDocuments] = useState(false);
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !email.trim()) return;
    setBusy(true);
    try {
      await onSave({
        name: name.trim(),
        relationship: relationship.trim(),
        email: email.trim(),
        canViewAssets,
        canViewLiabilities,
        canViewDocuments,
        status: 'PENDING',
      });
      onClose();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal open={open} title="Add Family Contact" onClose={onClose}>
      <form onSubmit={submit} className="space-y-3">
        <Field label="Name" required><input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} required /></Field>
        <Field label="Relationship" required><input className={inputCls} value={relationship} onChange={(e) => setRelationship(e.target.value)} required /></Field>
        <Field label="Email" required><input type="email" className={inputCls} value={email} onChange={(e) => setEmail(e.target.value)} required /></Field>
        <div className="space-y-2 pt-1 text-xs text-slate-700 dark:text-slate-300">
          <label className="flex items-center gap-2"><input type="checkbox" checked={canViewAssets} onChange={(e) => setCanViewAssets(e.target.checked)} /> Can view assets (planning flag)</label>
          <label className="flex items-center gap-2"><input type="checkbox" checked={canViewLiabilities} onChange={(e) => setCanViewLiabilities(e.target.checked)} /> Can view liabilities</label>
          <label className="flex items-center gap-2"><input type="checkbox" checked={canViewDocuments} onChange={(e) => setCanViewDocuments(e.target.checked)} /> Can view documents</label>
        </div>
        <div className="flex justify-end gap-2 pt-2">
          <button type="button" onClick={onClose} className={btnSecondary}>Cancel</button>
          <button type="submit" disabled={busy} className={btnPrimary}>{busy ? 'Saving...' : 'Save Contact'}</button>
        </div>
      </form>
    </Modal>
  );
}

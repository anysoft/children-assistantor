import {test} from 'node:test'
import assert from 'node:assert/strict'
import {scheduleFromCsv} from '../src/utils/scheduleCsv.ts'
const header='standardCode,standardName,countryCode,regionCode,version,sourceName,sourceUrl,effectiveFrom,effectiveTo,vaccineId,doseNumber,recommendedAgeMinDays,recommendedAgeMaxDays,recommendedIntervalDays,isRequired,notes,sortOrder\r\n'
const row='TEST,"Synthetic, not clinical",TEST,TEST,v1,Fixture,https://example.invalid/test,2020-01-01,,2098460815789604865,1,0,10,,false,"Quoted ""note""",0'
test('CSV preserves IDs, quotes, optional values and explicit boolean',()=>{
 const result=scheduleFromCsv('\uFEFF'+header+row+'\r\n')
 assert.equal(result.standardName,'Synthetic, not clinical')
 const entry=(result.entries as Record<string,unknown>[])[0]!
 assert.equal(entry.vaccineId,'2098460815789604865');assert.equal(entry.isRequired,false)
 assert.equal(entry.notes,'Quoted "note"');assert.equal(entry.recommendedIntervalDays,null)
 assert.equal(result.sourceVerified,undefined)
})
test('CSV rejects mixed provenance and versions',()=>assert.throws(()=>scheduleFromCsv(header+row+'\n'+row.replace(',v1,',',v2,')),/不能混用/))
test('CSV rejects missing provenance',()=>assert.throws(()=>scheduleFromCsv(header+row.replace('Fixture,',' ,')),/必填项/))
test('CSV rejects malformed quotes and boolean guesses',()=>{
 assert.throws(()=>scheduleFromCsv(header+row+'"'),/引号/)
 assert.throws(()=>scheduleFromCsv(header+row.replace(',false,',',yes,')),/true 或 false/)
})
test('CSV rejects duplicate headers, excessive rows and column count mismatch',()=>{
 assert.throws(()=>scheduleFromCsv(header.replace('standardCode','standardName')+row),/表头/)
 assert.throws(()=>scheduleFromCsv(header+Array(501).fill(row).join('\n')),/1–500/)
 assert.throws(()=>scheduleFromCsv(header+row+',extra'),/列数/)
})

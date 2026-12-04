import {test} from 'node:test'
import assert from 'node:assert/strict'
import {developmentFromCsv} from '../src/utils/developmentCsv.ts'
const header='standardCode,standardName,organization,version,sourceName,sourceUrl,licenseNote,effectiveDate,milestoneCode,domainId,nameCn,nameEn,description,applicableAgeMinMonths,applicableAgeMaxMonths,sortOrder'
const row='TEST,Synthetic,Test,v1,Synthetic only,https://example.invalid,Test only,,A,9223372036854775800,Test,,,0,12,0'
test('preserves IDs and requires a separate human verification',()=>{const data=developmentFromCsv(header+'\n'+row);assert.equal(data.sourceVerified,false);assert.equal((data.milestones as any[])[0].domainId,'9223372036854775800')})
test('rejects mixed versions, age inversion and duplicate columns',()=>{assert.throws(()=>developmentFromCsv(header+'\n'+row+'\n'+row.replace(',v1,',',v2,')));assert.throws(()=>developmentFromCsv(header+'\n'+row.replace(',0,12,0',',13,12,0')));assert.throws(()=>developmentFromCsv(header+',version\n'+row+',v1'))})
test('supports quoted commas and rejects unterminated quotes',()=>{const data=developmentFromCsv(header+'\n'+row.replace('Synthetic,','"Synthetic, sample",'));assert.equal(data.standardName,'Synthetic, sample');assert.throws(()=>developmentFromCsv(header+'\n"'+row))})
